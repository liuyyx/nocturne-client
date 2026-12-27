use crate::settings::{Lang, Store};
use std::{
    fs,
    io::{self, Write},
    path::{Path, PathBuf},
};

fn temp_path(path: &Path) -> io::Result<PathBuf> {
    let parent = path.parent().unwrap_or(Path::new("."));
    let file_name = path
        .file_name()
        .ok_or_else(|| io::Error::new(io::ErrorKind::InvalidInput, "missing file name"))?;
    let mut temp_name = file_name.to_os_string();
    temp_name.push(".new");
    Ok(parent.join(temp_name))
}

fn prepare_temp(path: &Path, bytes: &[u8]) -> io::Result<PathBuf> {
    let temp = temp_path(path)?;
    let parent = path.parent().unwrap_or(Path::new("."));
    fs::create_dir_all(parent)?;
    let result: io::Result<()> = (|| {
        let mut file = fs::OpenOptions::new()
            .write(true)
            .create(true)
            .truncate(true)
            .open(&temp)?;
        file.write_all(bytes)?;
        file.sync_all()?;
        drop(file);
        Ok(())
    })();
    if let Err(error) = result {
        let _ = fs::remove_file(&temp);
        return Err(error);
    }
    Ok(temp)
}

fn replace_temp(temp: &Path, path: &Path) -> io::Result<()> {
    fs::rename(temp, path)?;
    if let Some(parent) = path.parent() {
        if let Ok(directory) = fs::File::open(parent) {
            let _ = directory.sync_all();
        }
    }
    Ok(())
}

pub(crate) fn write_atomic(path: &Path, bytes: &[u8]) -> io::Result<()> {
    let temp = prepare_temp(path, bytes)?;
    if let Err(error) = replace_temp(&temp, path) {
        let _ = fs::remove_file(&temp);
        return Err(error);
    }
    Ok(())
}

pub struct ConfigFile {
    path: PathBuf,
}

impl ConfigFile {
    pub fn new(directory: impl AsRef<Path>) -> Self {
        Self {
            path: directory.as_ref().join("gui.conf"),
        }
    }

    pub fn path(&self) -> &Path {
        &self.path
    }

    pub fn backup_path(&self) -> PathBuf {
        let mut backup = self.path.clone().into_os_string();
        backup.push(".bak");
        PathBuf::from(backup)
    }

    pub fn load(&self) -> (Store, Option<String>) {
        let mut store = Store::demo(Lang::En);
        match fs::read_to_string(&self.path) {
            Ok(text) => match store.load_text_compat(&text) {
                Ok(_warnings) => (store, None),
                Err(error) => {
                    store = Store::demo(Lang::En);
                    store.set_read_only(Some(error.clone()));
                    (store, Some(error))
                }
            },
            Err(error) if error.kind() == io::ErrorKind::NotFound => (store, None),
            Err(error) => {
                let reason = format!("Cannot read {}: {error}", self.path.display());
                store.set_read_only(Some(reason.clone()));
                (store, Some(reason))
            }
        }
    }

    pub fn save(&self, store: &Store) -> io::Result<()> {
        let new_bytes = store.save_text().into_bytes();
        let current = match fs::read(&self.path) {
            Ok(bytes) => Some(bytes),
            Err(error) if error.kind() == io::ErrorKind::NotFound => None,
            Err(error) => return Err(error),
        };
        // 先准备新文件临时内容，失败时不触碰当前文件和旧备份。
        // Prepare the new temp first so failures leave current file and backup untouched.
        let new_temp = prepare_temp(&self.path, &new_bytes)?;
        let Some(old_bytes) = current else {
            if let Err(error) = replace_temp(&new_temp, &self.path) {
                let _ = fs::remove_file(&new_temp);
                return Err(error);
            }
            return Ok(());
        };
        let backup = self.backup_path();
        let backup_temp = match prepare_temp(&backup, &old_bytes) {
            Ok(temp) => temp,
            Err(error) => {
                let _ = fs::remove_file(&new_temp);
                return Err(error);
            }
        };
        let previous_backup = match fs::read(&backup) {
            Ok(bytes) => Some(bytes),
            Err(error) if error.kind() == io::ErrorKind::NotFound => None,
            Err(error) => {
                let _ = fs::remove_file(&new_temp);
                let _ = fs::remove_file(&backup_temp);
                return Err(error);
            }
        };
        if let Err(error) = replace_temp(&backup_temp, &backup) {
            let _ = fs::remove_file(&new_temp);
            let _ = fs::remove_file(&backup_temp);
            return Err(error);
        }
        if let Err(error) = replace_temp(&new_temp, &self.path) {
            match previous_backup {
                Some(bytes) => {
                    let _ = write_atomic(&backup, &bytes);
                }
                None => {
                    let _ = fs::remove_file(&backup);
                }
            }
            let _ = fs::remove_file(&new_temp);
            return Err(error);
        }
        Ok(())
    }

    pub fn rollback(&self) -> io::Result<()> {
        let backup = self.backup_path();
        let text = fs::read_to_string(&backup).map_err(|error| {
            if error.kind() == io::ErrorKind::NotFound {
                io::Error::new(
                    io::ErrorKind::NotFound,
                    format!("backup not found: {}", backup.display()),
                )
            } else {
                io::Error::new(
                    error.kind(),
                    format!("cannot read backup {}: {error}", backup.display()),
                )
            }
        })?;
        let mut store = Store::demo(Lang::En);
        if let Err(error) = store.load_text_compat(&text) {
            return Err(io::Error::new(
                io::ErrorKind::InvalidData,
                format!("invalid backup {}: {error}", backup.display()),
            ));
        }
        write_atomic(&self.path, text.as_bytes())
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::settings::Value;
    use std::time::{SystemTime, UNIX_EPOCH};

    fn temp_dir() -> PathBuf {
        let nanos = SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .unwrap()
            .as_nanos();
        std::env::temp_dir().join(format!("nocturne-gui-test-{nanos}"))
    }

    #[test]
    fn missing_file_uses_defaults_without_creating_it() {
        let dir = temp_dir();
        let config = ConfigFile::new(&dir);
        let (store, error) = config.load();
        assert!(error.is_none());
        assert!(!config.path().exists());
        assert_eq!(store.get("names"), Some(&Value::Bool(true)));
        let _ = fs::remove_dir_all(dir);
    }

    #[test]
    fn save_and_load_round_trip() {
        let dir = temp_dir();
        let config = ConfigFile::new(&dir);
        let mut store = Store::demo(Lang::En);
        store.set("nameScale", Value::Int(150)).unwrap();
        store.set("accent", Value::Color(0x1020_3040)).unwrap();
        config.save(&store).unwrap();
        let (loaded, error) = config.load();
        assert!(error.is_none());
        for def in store.defs() {
            assert_eq!(loaded.get(def.id), store.get(def.id), "{}", def.id);
        }
        let _ = fs::remove_dir_all(dir);
    }

    #[test]
    fn compat_unknown_setting_warns_and_keeps_known_values() {
        let dir = temp_dir();
        fs::create_dir_all(&dir).unwrap();
        let config = ConfigFile::new(&dir);
        fs::write(
            config.path(),
            "nocturne-ui 1\nnames false\noldControl true\n",
        )
        .unwrap();
        let (store, error) = config.load();
        assert!(error.is_none());
        assert_eq!(store.get("names"), Some(&Value::Bool(false)));
        assert_eq!(store.load_warnings().len(), 1);
        assert!(store.load_warnings()[0].contains("oldControl"));
        let _ = fs::remove_dir_all(dir);
    }

    #[test]
    fn invalid_file_is_read_only_and_preserved() {
        let dir = temp_dir();
        fs::create_dir_all(&dir).unwrap();
        let config = ConfigFile::new(&dir);
        fs::write(config.path(), "nocturne-ui 1\nnameScale 999\n").unwrap();
        let (store, error) = config.load();
        assert!(error.is_some());
        assert!(store.read_only().is_some());
        assert_eq!(
            fs::read_to_string(config.path()).unwrap(),
            "nocturne-ui 1\nnameScale 999\n"
        );
        let _ = fs::remove_dir_all(dir);
    }

    #[test]
    fn stale_temporary_is_ignored_then_replaced() {
        let dir = temp_dir();
        let config = ConfigFile::new(&dir);
        let mut store = Store::demo(Lang::En);
        store.set("nameScale", Value::Int(150)).unwrap();
        config.save(&store).unwrap();
        let temp = dir.join("gui.conf.new");
        fs::write(&temp, "truncated partial write").unwrap();
        let (loaded, error) = config.load();
        assert!(error.is_none());
        assert_eq!(loaded.get("nameScale"), Some(&Value::Int(150)));
        store.set("nameScale", Value::Int(175)).unwrap();
        config.save(&store).unwrap();
        assert!(!temp.exists());
        assert_eq!(
            ConfigFile::new(&dir).load().0.get("nameScale"),
            Some(&Value::Int(175))
        );
        let _ = fs::remove_dir_all(dir);
    }

    #[test]
    fn failed_replace_preserves_old_file_and_removes_partial_temp() {
        let dir = temp_dir();
        fs::create_dir_all(&dir).unwrap();
        let config = ConfigFile::new(&dir);
        let mut store = Store::demo(Lang::En);
        store.set("names", Value::Bool(false)).unwrap();
        config.save(&store).unwrap();
        let before = fs::read(config.path()).unwrap();
        let temp = dir.join("gui.conf.new");
        fs::create_dir(&temp).unwrap();
        store.set("names", Value::Bool(true)).unwrap();
        assert!(config.save(&store).is_err());
        assert_eq!(fs::read(config.path()).unwrap(), before);
        fs::remove_dir(&temp).unwrap();
        let (loaded, error) = config.load();
        assert!(error.is_none());
        assert_eq!(loaded.get("names"), Some(&Value::Bool(false)));
        let _ = fs::remove_dir_all(dir);
    }

    #[test]
    fn old_backup_does_not_override_current_file() {
        let dir = temp_dir();
        fs::create_dir_all(&dir).unwrap();
        let config = ConfigFile::new(&dir);
        let mut store = Store::demo(Lang::En);
        store.set("nameScale", Value::Int(150)).unwrap();
        config.save(&store).unwrap();
        let backup = dir.join("gui.conf.bak");
        fs::write(&backup, "nocturne-ui 1\nnames false\nnameScale 50\n").unwrap();
        let (loaded, error) = config.load();
        assert!(error.is_none());
        assert_eq!(loaded.get("names"), Some(&Value::Bool(true)));
        assert_eq!(loaded.get("nameScale"), Some(&Value::Int(150)));
        assert_eq!(
            fs::read_to_string(&backup).unwrap(),
            "nocturne-ui 1\nnames false\nnameScale 50\n"
        );
        let _ = fs::remove_dir_all(dir);
    }

    #[cfg(target_os = "linux")]
    #[test]
    fn disk_full_preserves_old_file() {
        use std::os::unix::fs::symlink;
        let dir = temp_dir();
        fs::create_dir_all(&dir).unwrap();
        let config = ConfigFile::new(&dir);
        let mut store = Store::demo(Lang::En);
        store.set("nameScale", Value::Int(125)).unwrap();
        config.save(&store).unwrap();
        let before = fs::read(config.path()).unwrap();
        symlink("/dev/full", dir.join("gui.conf.new")).unwrap();
        store.set("nameScale", Value::Int(180)).unwrap();
        let error = config.save(&store).unwrap_err();
        assert_eq!(error.raw_os_error(), Some(28), "{error}");
        assert_eq!(fs::read(config.path()).unwrap(), before);
        assert!(!dir.join("gui.conf.new").exists());
        assert_eq!(
            ConfigFile::new(&dir).load().0.get("nameScale"),
            Some(&Value::Int(125))
        );
        let _ = fs::remove_dir_all(dir);
    }

    #[test]
    fn first_save_has_no_backup_and_later_saves_rotate_previous_content() {
        let dir = temp_dir();
        let config = ConfigFile::new(&dir);
        assert_eq!(config.backup_path(), dir.join("gui.conf.bak"));
        let mut store = Store::demo(Lang::En);
        store.set("nameScale", Value::Int(150)).unwrap();
        config.save(&store).unwrap();
        assert!(!config.backup_path().exists());
        let first = fs::read_to_string(config.path()).unwrap();
        store.set("nameScale", Value::Int(175)).unwrap();
        config.save(&store).unwrap();
        assert_eq!(fs::read_to_string(config.backup_path()).unwrap(), first);
        let second = fs::read_to_string(config.path()).unwrap();
        assert!(second.contains("nameScale 175"));
        store.set("nameScale", Value::Int(200)).unwrap();
        config.save(&store).unwrap();
        assert_eq!(fs::read_to_string(config.backup_path()).unwrap(), second);
        assert!(fs::read_to_string(config.path()).unwrap().contains("nameScale 200"));
        let _ = fs::remove_dir_all(dir);
    }

    #[test]
    fn rollback_restores_previous_config_and_keeps_backup() {
        let dir = temp_dir();
        let config = ConfigFile::new(&dir);
        let mut store = Store::demo(Lang::En);
        store.set("nameScale", Value::Int(150)).unwrap();
        config.save(&store).unwrap();
        store.set("nameScale", Value::Int(175)).unwrap();
        config.save(&store).unwrap();
        let backup_before = fs::read(config.backup_path()).unwrap();
        config.rollback().unwrap();
        let (loaded, error) = config.load();
        assert!(error.is_none());
        assert_eq!(loaded.get("nameScale"), Some(&Value::Int(150)));
        assert_eq!(fs::read(config.path()).unwrap(), backup_before);
        assert_eq!(fs::read(config.backup_path()).unwrap(), backup_before);
        let _ = fs::remove_dir_all(dir);
    }

    #[test]
    fn rollback_missing_or_invalid_backup_preserves_current_file() {
        let dir = temp_dir();
        let config = ConfigFile::new(&dir);
        let mut store = Store::demo(Lang::En);
        store.set("nameScale", Value::Int(150)).unwrap();
        config.save(&store).unwrap();
        let before = fs::read(config.path()).unwrap();
        let error = config.rollback().unwrap_err();
        assert_eq!(error.kind(), io::ErrorKind::NotFound);
        assert!(error.to_string().contains("backup"));
        assert_eq!(fs::read(config.path()).unwrap(), before);
        fs::write(config.backup_path(), "nocturne-ui 1\nnameScale 999\n").unwrap();
        let error = config.rollback().unwrap_err();
        assert_eq!(error.kind(), io::ErrorKind::InvalidData);
        assert!(error.to_string().contains("invalid backup"));
        assert_eq!(fs::read(config.path()).unwrap(), before);
        let _ = fs::remove_dir_all(dir);
    }

    #[test]
    fn failed_save_preserves_current_file_and_backup() {
        let dir = temp_dir();
        let config = ConfigFile::new(&dir);
        let mut store = Store::demo(Lang::En);
        store.set("nameScale", Value::Int(150)).unwrap();
        config.save(&store).unwrap();
        store.set("nameScale", Value::Int(175)).unwrap();
        config.save(&store).unwrap();
        let current_before = fs::read(config.path()).unwrap();
        let backup_before = fs::read(config.backup_path()).unwrap();
        let new_temp = dir.join("gui.conf.new");
        fs::create_dir(&new_temp).unwrap();
        store.set("nameScale", Value::Int(200)).unwrap();
        assert!(config.save(&store).is_err());
        assert_eq!(fs::read(config.path()).unwrap(), current_before);
        assert_eq!(fs::read(config.backup_path()).unwrap(), backup_before);
        fs::remove_dir(&new_temp).unwrap();
        let backup_temp = dir.join("gui.conf.bak.new");
        fs::create_dir(&backup_temp).unwrap();
        assert!(config.save(&store).is_err());
        assert_eq!(fs::read(config.path()).unwrap(), current_before);
        assert_eq!(fs::read(config.backup_path()).unwrap(), backup_before);
        assert!(!new_temp.exists());
        fs::remove_dir(&backup_temp).unwrap();
        let _ = fs::remove_dir_all(dir);
    }

    #[test]
    fn atomic_replace_leaves_valid_file() {
        let dir = temp_dir();
        let config = ConfigFile::new(&dir);
        let mut store = Store::demo(Lang::En);
        store.set("nameScale", Value::Int(150)).unwrap();
        config.save(&store).unwrap();
        store.set("nameScale", Value::Int(200)).unwrap();
        config.save(&store).unwrap();
        let text = fs::read_to_string(config.path()).unwrap();
        assert!(text.contains("nameScale 200"));
        assert!(!dir.join("gui.conf.new").exists());
        let _ = fs::remove_dir_all(dir);
    }
}
