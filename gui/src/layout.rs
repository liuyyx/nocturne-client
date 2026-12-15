use std::{
    collections::BTreeMap,
    fs, io,
    path::{Path, PathBuf},
};

#[derive(Clone, Debug, PartialEq)]
pub struct PanelState {
    pub x: f32,
    pub y: f32,
    pub collapsed: bool,
}

impl Default for PanelState {
    fn default() -> Self {
        Self {
            x: 0.0,
            y: 0.0,
            collapsed: false,
        }
    }
}

#[derive(Clone, Debug, PartialEq)]
pub struct UiLayout {
    pub shell: String,
    pub category: usize,
    pub order: Vec<String>,
    pub panels: BTreeMap<String, PanelState>,
}

impl Default for UiLayout {
    fn default() -> Self {
        Self {
            shell: String::new(),
            category: 0,
            order: Vec::new(),
            panels: BTreeMap::new(),
        }
    }
}

#[derive(Clone, Debug)]
pub struct UiStore {
    path: PathBuf,
}

impl UiStore {
    pub fn new(directory: impl AsRef<Path>) -> Self {
        Self {
            path: directory.as_ref().join("gui-ui.conf"),
        }
    }

    pub fn load(&self) -> UiLayout {
        let Ok(text) = fs::read_to_string(&self.path) else {
            return UiLayout::default();
        };
        parse_layout(&text).unwrap_or_default()
    }

    pub fn save(&self, layout: &UiLayout) -> io::Result<()> {
        let parent = self.path.parent().unwrap_or(Path::new("."));
        fs::create_dir_all(parent)?;
        let tmp = self.path.with_extension("conf.new");
        let mut out = String::from("nocturne-ui-layout 1\n");
        out.push_str("shell ");
        out.push_str(&layout.shell);
        out.push('\n');
        out.push_str(&format!("category {}\n", layout.category));
        out.push_str("order ");
        out.push_str(&layout.order.join(","));
        out.push('\n');
        for (name, panel) in &layout.panels {
            out.push_str(&format!(
                "panel {} {} {} {}\n",
                name, panel.x, panel.y, panel.collapsed
            ));
        }
        fs::write(&tmp, out)?;
        fs::rename(tmp, &self.path)
    }
}

fn parse_layout(text: &str) -> Option<UiLayout> {
    let mut lines = text.lines();
    if lines.next()?.trim() != "nocturne-ui-layout 1" {
        return None;
    }
    let mut layout = UiLayout::default();
    for line in lines {
        let line = line.trim();
        if line.is_empty() {
            continue;
        }
        let parts: Vec<&str> = line.split_whitespace().collect();
        match parts.as_slice() {
            ["shell", shell @ ("Fatality" | "Dropdown")] => layout.shell = (*shell).to_string(),
            ["category", category] => {
                layout.category = category.parse().ok()?;
            }
            ["order", order] => {
                layout.order = order
                    .split(',')
                    .filter(|item| !item.is_empty())
                    .map(str::to_string)
                    .collect();
            }
            ["panel", name, x, y, collapsed] => {
                let x = x.parse().ok()?;
                let y = y.parse().ok()?;
                let collapsed = collapsed.parse().ok()?;
                layout
                    .panels
                    .insert((*name).to_string(), PanelState { x, y, collapsed });
            }
            _ => return None,
        }
    }
    Some(layout)
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::time::{SystemTime, UNIX_EPOCH};

    fn temp_dir() -> PathBuf {
        let nanos = SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .unwrap()
            .as_nanos();
        std::env::temp_dir().join(format!("nocturne-layout-test-{nanos}"))
    }

    #[test]
    fn missing_layout_uses_default() {
        let dir = temp_dir();
        let store = UiStore::new(&dir);
        let layout = store.load();
        assert!(layout.shell.is_empty());
        assert!(layout.panels.is_empty());
    }

    #[test]
    fn layout_round_trips_panels_and_shell() {
        let dir = temp_dir();
        let store = UiStore::new(&dir);
        let mut layout = UiLayout {
            shell: "Dropdown".into(),
            category: 2,
            order: vec!["Rendering".into(), "World".into()],
            panels: BTreeMap::new(),
        };
        layout.panels.insert(
            "Rendering".into(),
            PanelState {
                x: 42.5,
                y: 88.0,
                collapsed: true,
            },
        );
        store.save(&layout).unwrap();
        assert_eq!(store.load(), layout);
        let _ = fs::remove_dir_all(dir);
    }

    #[test]
    fn malformed_layout_is_ignored() {
        let dir = temp_dir();
        fs::create_dir_all(&dir).unwrap();
        let store = UiStore::new(&dir);
        fs::write(dir.join("gui-ui.conf"), "bad\nshell Dropdown\n").unwrap();
        assert_eq!(store.load(), UiLayout::default());
        let _ = fs::remove_dir_all(dir);
    }
}
