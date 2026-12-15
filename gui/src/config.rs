use crate::settings::{Lang, Store};
use std::{
    fs, io,
    path::{Path, PathBuf},
};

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

    pub fn load(&self) -> (Store, Option<String>) {
        let mut store = Store::demo(Lang::En);
        match fs::read_to_string(&self.path) {
            Ok(text) => match store.load_text(&text) {
                Ok(()) => (store, None),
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
        let parent = self.path.parent().unwrap_or(Path::new("."));
        fs::create_dir_all(parent)?;
        let tmp = self.path.with_extension("conf.new");
        fs::write(&tmp, store.save_text())?;
        fs::rename(tmp, &self.path)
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
        store
            .set("displayName", Value::Text("夜间 A".into()))
            .unwrap();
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
        assert!(!config.path().with_extension("conf.new").exists());
        let _ = fs::remove_dir_all(dir);
    }
}
