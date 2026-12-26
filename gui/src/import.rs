use crate::{
    config::ConfigFile,
    settings::{Store, Value},
};
use serde_json::Value as Json;
use std::{fs, path::Path};

#[derive(Clone, Copy, PartialEq, Eq, Debug)]
pub enum Action {
    Preview,
    Apply,
}

#[derive(Default, Debug)]
struct Mapped {
    names: Option<bool>,
    name_scale: Option<i64>,
}

fn render(value: &Json) -> String {
    value.to_string()
}

fn parse_legacy(text: &str) -> Result<(Mapped, Vec<String>, Vec<String>, Vec<String>), String> {
    let root: Json =
        serde_json::from_str(text).map_err(|error| format!("Invalid legacy JSON: {error}"))?;
    let object = root
        .as_object()
        .ok_or_else(|| "Legacy sample must be a JSON object".to_string())?;
    match object.get("version") {
        Some(version) if version.as_u64() == Some(1) => {}
        Some(version) => {
            return Err(format!("Unsupported legacy version: {}", render(version)));
        }
        None => return Err("Missing legacy version".into()),
    }
    let modules = object
        .get("modules")
        .and_then(Json::as_object)
        .ok_or_else(|| "Missing modules object".to_string())?;
    let name_tags = modules
        .get("NameTags")
        .and_then(Json::as_object)
        .ok_or_else(|| "Missing modules.NameTags".to_string())?;
    let enabled = name_tags
        .get("enabled")
        .and_then(Json::as_bool)
        .ok_or_else(|| "modules.NameTags.enabled must be boolean".to_string())?;
    let values = match name_tags.get("values") {
        Some(Json::Object(values)) => values,
        Some(_) => return Err("modules.NameTags.values must be an object".into()),
        None => return Err("Missing modules.NameTags.values object".into()),
    };
    let mut mapped = Mapped {
        names: Some(enabled),
        name_scale: None,
    };
    let mut converted = vec!["mapped: modules.NameTags.enabled -> names".to_string()];
    let mut excluded = Vec::new();
    let mut unknown = Vec::new();
    for (key, value) in name_tags {
        if !matches!(key.as_str(), "enabled" | "bind" | "values") {
            unknown.push(format!(
                "unrecognized: modules.NameTags.{key}={}",
                render(value)
            ));
        }
    }
    if let Some(value) = name_tags.get("bind") {
        excluded.push(format!(
            "excluded: modules.NameTags.bind={} (legacy module hotkey not migrated)",
            render(value)
        ));
    }
    for (key, value) in modules {
        if key != "NameTags" {
            unknown.push(format!("unrecognized: modules.{key}={}", render(value)));
        }
    }
    for (key, value) in object {
        if !matches!(key.as_str(), "version" | "modules") {
            unknown.push(format!("unrecognized: {key}={}", render(value)));
        }
    }
    for (key, value) in values {
        let path = format!("modules.NameTags.values.{key}");
        match key.as_str() {
            "scale" => {
                let number = value
                    .as_f64()
                    .filter(|number| number.is_finite())
                    .ok_or_else(|| format!("{path} must be a finite number"))?;
                if !(0.25..=2.0).contains(&number) {
                    return Err(format!("{path} out of legacy range 0.25..2.0: {number}"));
                }
                let percent = (number * 100.0).round() as i64;
                let clamped = ((percent.clamp(50, 200) + 2) / 5 * 5).clamp(50, 200);
                mapped.name_scale = Some(clamped);
                converted.push(format!(
                    "converted: {path} -> nameScale (x100 -> {percent}%, target {clamped}%)"
                ));
                if clamped != percent {
                    excluded.push(format!(
                        "rounded: {path}={} ({percent}% adjusted to target step 5 -> {clamped}%)",
                        render(value)
                    ));
                }
            }
            "showOwn" => excluded.push(format!(
                "excluded: {path}={} (no equivalent target setting)",
                render(value)
            )),
            _ => unknown.push(format!("unrecognized: {path}={}", render(value))),
        }
    }
    Ok((mapped, converted, excluded, unknown))
}

fn changes(store: &Store, mapped: &Mapped) -> Vec<String> {
    let mut lines = Vec::new();
    if let Some(names) = mapped.names {
        let current = store.get("names").cloned().unwrap_or(Value::Bool(true));
        let next = Value::Bool(names);
        if current != next {
            lines.push(format!(
                "change: names: {} -> {}",
                current.config(),
                next.config()
            ));
        }
    }
    if let Some(scale) = mapped.name_scale {
        let current = store.get("nameScale").cloned().unwrap_or(Value::Int(100));
        let next = Value::Int(scale);
        if current != next {
            lines.push(format!(
                "change: nameScale: {} -> {}",
                current.config(),
                next.config()
            ));
        }
    }
    lines
}

fn execute(legacy_path: &Path, state_dir: &Path, action: Action) -> Result<String, String> {
    let source = fs::read_to_string(legacy_path)
        .map_err(|error| format!("Cannot read {}: {error}", legacy_path.display()))?;
    let (mapped, converted, excluded, unknown) = parse_legacy(&source)?;
    let config = ConfigFile::new(state_dir);
    let (mut store, error) = config.load();
    if let Some(error) = error {
        return Err(error);
    }
    let changes = changes(&store, &mapped);
    let mut lines = vec![match action {
        Action::Preview => "Preview".to_string(),
        Action::Apply => "Apply".to_string(),
    }];
    for warning in store.load_warnings() {
        lines.push(format!("warning: {warning}"));
    }
    lines.extend(converted);
    lines.extend(excluded);
    lines.extend(unknown);
    lines.extend(changes.clone());
    if action == Action::Apply && !changes.is_empty() {
        if let Some(names) = mapped.names {
            store
                .set("names", Value::Bool(names))
                .map_err(|error| format!("Cannot apply names: {error}"))?;
        }
        if let Some(scale) = mapped.name_scale {
            store
                .set("nameScale", Value::Int(scale))
                .map_err(|error| format!("Cannot apply nameScale: {error}"))?;
        }
        config
            .save(&store)
            .map_err(|error| format!("Cannot save {}: {error}", config.path().display()))?;
        lines.push(format!("wrote {}", config.path().display()));
    } else if action == Action::Apply {
        lines.push("no changes".into());
    } else {
        lines.push(if changes.is_empty() {
            "no changes".into()
        } else {
            "preview only; no files written".into()
        });
    }
    Ok(lines.join("\n"))
}

pub fn run(legacy_path: &Path, state_dir: &Path, action: Action) -> Result<(), String> {
    let output = execute(legacy_path, state_dir, action)?;
    println!("{output}");
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::{
        os::unix::fs::PermissionsExt,
        path::PathBuf,
        time::{SystemTime, UNIX_EPOCH},
    };

    fn temp_dir(label: &str) -> PathBuf {
        let nanos = SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .unwrap()
            .as_nanos();
        std::env::temp_dir().join(format!("nocturne-import-{label}-{nanos}"))
    }

    fn sample() -> &'static str {
        r#"{
            "version": 1,
            "profile": "sanitized-sample",
            "modules": {
                "NameTags": {
                    "enabled": true,
                    "bind": 82,
                    "values": {"scale": 1.5, "showOwn": false, "rainbow": true}
                },
                "TargetHud": {"enabled": false, "bind": 0, "values": {}}
            }
        }"#
    }

    #[test]
    fn preview_apply_repeat_and_source_unchanged() {
        let dir = temp_dir("normal");
        fs::create_dir_all(&dir).unwrap();
        let source = dir.join("modules.json");
        fs::write(&source, sample()).unwrap();
        let before = fs::read(&source).unwrap();
        let state = dir.join("state");
        let preview = execute(&source, &state, Action::Preview).unwrap();
        assert!(preview.contains("Preview"));
        assert!(preview.contains("change: nameScale: 125 -> 150"));
        assert!(preview.contains("modules.NameTags.bind=82"));
        assert!(preview.contains("modules.NameTags.values.showOwn=false"));
        assert!(preview.contains("profile=\"sanitized-sample\""));
        assert!(preview.contains("rainbow=true"));
        assert!(!state.exists(), "preview must not create target");
        let applied = execute(&source, &state, Action::Apply).unwrap();
        assert!(applied.contains("wrote"));
        let target = state.join("gui.conf");
        let text = fs::read_to_string(&target).unwrap();
        assert!(text.contains("names true"));
        assert!(text.contains("nameScale 150"));
        assert!(!text.contains("rainbow"));
        assert_eq!(fs::read(&source).unwrap(), before);
        let first = fs::read(&target).unwrap();
        let repeat = execute(&source, &state, Action::Apply).unwrap();
        assert!(repeat.contains("no changes"));
        assert_eq!(fs::read(&target).unwrap(), first);
        assert_eq!(fs::read(&source).unwrap(), before);
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn corrupt_legacy_and_future_version_leave_target_untouched() {
        let dir = temp_dir("bad");
        fs::create_dir_all(&dir).unwrap();
        let source = dir.join("modules.json");
        let state = dir.join("state");
        fs::write(&source, "{ not json").unwrap();
        assert!(execute(&source, &state, Action::Apply).is_err());
        assert!(!state.join("gui.conf").exists());
        fs::write(
            &source,
            r#"{"version":2,"modules":{"NameTags":{"enabled":true,"values":{"scale":1.0}}}}"#,
        )
        .unwrap();
        let error = execute(&source, &state, Action::Apply).unwrap_err();
        assert!(error.contains("Unsupported legacy version: 2"), "{error}");
        assert!(!state.join("gui.conf").exists());
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn future_target_and_read_only_directory_are_refused() {
        let dir = temp_dir("readonly");
        fs::create_dir_all(&dir).unwrap();
        let source = dir.join("modules.json");
        fs::write(&source, sample()).unwrap();
        let state = dir.join("state");
        fs::create_dir_all(&state).unwrap();
        let target = state.join("gui.conf");
        fs::write(&target, "nocturne-ui 2\nnames true\n").unwrap();
        let before = fs::read(&target).unwrap();
        let error = execute(&source, &state, Action::Apply).unwrap_err();
        assert!(error.contains("Unsupported"), "{error}");
        assert_eq!(fs::read(&target).unwrap(), before);
        fs::remove_file(&target).unwrap();
        let mut permissions = fs::metadata(&state).unwrap().permissions();
        permissions.set_mode(0o555);
        fs::set_permissions(&state, permissions).unwrap();
        let result = execute(&source, &state, Action::Apply);
        let mut permissions = fs::metadata(&state).unwrap().permissions();
        permissions.set_mode(0o755);
        fs::set_permissions(&state, permissions).unwrap();
        assert!(result.is_err(), "read-only target directory must fail");
        assert!(!target.exists());
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn scale_conversion_range_and_clamp() {
        let dir = temp_dir("scale");
        fs::create_dir_all(&dir).unwrap();
        let source = dir.join("modules.json");
        let state = dir.join("state");
        for (scale, expected) in [("0.25", 50), ("0.5", 50), ("2.0", 200), ("1.337", 135)] {
            fs::write(
                &source,
                format!(
                    r#"{{"version":1,"modules":{{"NameTags":{{"enabled":false,"values":{{"scale":{scale}}}}}}}}}"#
                ),
            )
            .unwrap();
            let _ = fs::remove_dir_all(&state);
            let output = execute(&source, &state, Action::Apply).unwrap();
            assert!(
                output.contains(&format!("target {expected}%")),
                "{scale}: {output}"
            );
            let text = fs::read_to_string(state.join("gui.conf")).unwrap();
            assert!(
                text.contains(&format!("nameScale {expected}")),
                "{scale}: {text}"
            );
        }
        for scale in ["0.1", "2.5", "true", "\"1.5\""] {
            fs::write(
                &source,
                format!(
                    r#"{{"version":1,"modules":{{"NameTags":{{"enabled":true,"values":{{"scale":{scale}}}}}}}}}"#
                ),
            )
            .unwrap();
            assert!(execute(&source, &state, Action::Preview).is_err());
        }
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn unknown_keys_are_reported_and_not_written() {
        let dir = temp_dir("unknown");
        fs::create_dir_all(&dir).unwrap();
        let source = dir.join("modules.json");
        let state = dir.join("state");
        fs::write(
            &source,
            r#"{"version":1,"extra":7,"modules":{"NameTags":{"enabled":false,"bind":82,"future":1,"values":{"scale":1.25,"showOwn":true,"other":"x"}}}}"#,
        )
        .unwrap();
        let output = execute(&source, &state, Action::Apply).unwrap();
        assert!(output.contains("unrecognized: extra=7"));
        assert!(output.contains("unrecognized: modules.NameTags.future=1"));
        assert!(output.contains("unrecognized: modules.NameTags.values.other=\"x\""));
        assert!(output.contains("excluded:"));
        let text = fs::read_to_string(state.join("gui.conf")).unwrap();
        assert!(text.contains("names false"));
        assert!(text.contains("nameScale 125"));
        assert!(!text.contains("other"));
        assert!(!text.contains("future"));
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn missing_values_or_wrong_types_are_rejected() {
        let dir = temp_dir("types");
        fs::create_dir_all(&dir).unwrap();
        let source = dir.join("modules.json");
        let state = dir.join("state");
        for text in [
            r#"{"version":1,"modules":{"NameTags":{"enabled":"true","values":{}}}}"#,
            r#"{"version":1,"modules":{"NameTags":{"enabled":true,"values":[]}}}"#,
            r#"{"version":1,"modules":{"NameTags":{"enabled":true}}}"#,
            r#"{"version":1,"modules":{}}"#,
            r#"{"version":1}"#,
        ] {
            fs::write(&source, text).unwrap();
            assert!(execute(&source, &state, Action::Preview).is_err(), "{text}");
        }
        assert!(!state.exists());
        fs::remove_dir_all(dir).unwrap();
    }
}
