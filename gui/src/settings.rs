use std::collections::{BTreeMap, BTreeSet};

pub const DEFAULT_OVERLAY_KEY_TOKEN: &str = "RSHIFT";
pub const DEFAULT_OVERLAY_KEY_LABEL: &str = "Right Shift";

pub const HOST_SETTINGS: &[&str] = &[
    "names",
    "nameScale",
    "worldEsp",
    "worldTraj",
    "worldOre",
    "killAura",
    "killAuraRange",
    "killAuraCps",
    "killAuraPlayers",
    "killAuraMobs",
    "killAuraAnimals",
    "killAuraVillagers",
    "killAuraEsp",
    "scaffold",
    "scaffoldDelay",
    "stealer",
    "stealerEnderChest",
    "invManager",
    "invManagerDelay",
    "hudTarget",
    "hudArrayList",
    "hudKeybinds",
    "hudKeystrokes",
    "hudPotions",
    "hudNotifications",
    "hudInventory",
];

#[derive(Clone, Copy, PartialEq, Eq, Debug)]
pub enum Lang {
    En,
    Zh,
}

impl Lang {
    pub fn pick(self, en: &'static str, zh: &'static str) -> &'static str {
        match self {
            Self::En => en,
            Self::Zh => zh,
        }
    }
}

#[derive(Clone, PartialEq, Eq, Debug)]
pub struct Chord {
    pub key: String,
    pub ctrl: bool,
    pub shift: bool,
    pub alt: bool,
}

impl Chord {
    pub fn name(&self) -> String {
        let mut parts = Vec::new();
        if self.ctrl {
            parts.push("Ctrl");
        }
        if self.alt {
            parts.push("Alt");
        }
        if self.shift {
            parts.push("Shift");
        }
        parts.push(self.key.as_str());
        parts.join("+")
    }

    pub fn parse(text: &str) -> Result<Self, String> {
        if text == "none" {
            return Err("unbound".into());
        }
        let mut ctrl = false;
        let mut shift = false;
        let mut alt = false;
        let mut key = None;
        for part in text.split('+') {
            match part {
                "Ctrl" => ctrl = true,
                "Shift" => shift = true,
                "Alt" => alt = true,
                "" => return Err(format!("Invalid chord: {text}")),
                other => {
                    if key.is_some() {
                        return Err(format!("Invalid chord: {text}"));
                    }
                    if other.len() > 24 || !other.chars().all(|ch| ch.is_ascii_graphic()) {
                        return Err(format!("Unknown key: {other}"));
                    }
                    key = Some(other.to_string());
                }
            }
        }
        let key = key.ok_or_else(|| format!("Missing key: {text}"))?;
        Ok(Self {
            key,
            ctrl,
            shift,
            alt,
        })
    }
}

#[derive(Clone, PartialEq, Debug)]
pub enum Value {
    Bool(bool),
    Int(i64),
    Multi(u8),
    Color(u32),
    Key(Option<Chord>),
    Text(String),
}

impl Value {
    pub fn config(&self) -> String {
        match self {
            Self::Bool(value) => value.to_string(),
            Self::Int(value) => value.to_string(),
            Self::Multi(value) => value.to_string(),
            Self::Color(value) => format!("#{value:08X}"),
            Self::Key(None) => "none".into(),
            Self::Key(Some(chord)) => chord.name(),
            Self::Text(text) => quote(text),
        }
    }
}

fn quote(text: &str) -> String {
    let mut out = String::from("\"");
    for ch in text.chars() {
        match ch {
            '"' => out.push_str("\\\""),
            '\\' => out.push_str("\\\\"),
            '\n' => out.push_str("\\n"),
            '\r' => out.push_str("\\r"),
            '\t' => out.push_str("\\t"),
            ch if ch.is_control() => out.push_str(&format!("\\u{{{:x}}}", ch as u32)),
            ch => out.push(ch),
        }
    }
    out.push('"');
    out
}

#[derive(Clone, PartialEq, Debug)]
pub enum Kind {
    Toggle,
    Radio(&'static [(&'static str, &'static str)]),
    Multi(&'static [(&'static str, &'static str)]),
    Slider {
        min: i64,
        max: i64,
        step: i64,
        scale: i64,
        unit: &'static str,
    },
    Color,
    Key,
    Text {
        max_chars: usize,
    },
    Button,
}

#[derive(Clone, Debug)]
pub struct SettingDef {
    pub id: &'static str,
    pub group_en: &'static str,
    pub group_zh: &'static str,
    pub name_en: &'static str,
    pub name_zh: &'static str,
    pub kind: Kind,
    pub default: Value,
    pub unavailable: Option<(&'static str, &'static str)>,
}

pub struct Store {
    defs: Vec<SettingDef>,
    values: BTreeMap<&'static str, Value>,
    errors: BTreeMap<&'static str, String>,
    lang: Lang,
    revision: u64,
    read_only: Option<String>,
    load_warnings: Vec<String>,
}

impl Store {
    pub fn demo(lang: Lang) -> Self {
        let mut store = Self {
            defs: demo_defs(),
            values: BTreeMap::new(),
            errors: BTreeMap::new(),
            lang,
            revision: 0,
            read_only: None,
            load_warnings: Vec::new(),
        };
        for def in &store.defs {
            store.values.insert(def.id, def.default.clone());
        }
        store
    }

    pub fn defs(&self) -> &[SettingDef] {
        &self.defs
    }

    pub fn def(&self, id: &str) -> Option<&SettingDef> {
        self.defs.iter().find(|def| def.id == id)
    }

    pub fn get(&self, id: &str) -> Option<&Value> {
        self.values.get(id)
    }

    pub fn error(&self, id: &str) -> Option<&str> {
        self.errors.get(id).map(String::as_str)
    }

    pub fn lang(&self) -> Lang {
        self.lang
    }

    pub fn set_lang(&mut self, lang: Lang) {
        self.lang = lang;
    }

    pub fn revision(&self) -> u64 {
        self.revision
    }

    pub fn read_only(&self) -> Option<&str> {
        self.read_only.as_deref()
    }

    pub fn set_read_only(&mut self, reason: Option<String>) {
        self.read_only = reason;
    }

    pub fn load_warnings(&self) -> &[String] {
        &self.load_warnings
    }

    pub fn title(&self, def: &SettingDef) -> &'static str {
        self.lang.pick(def.name_en, def.name_zh)
    }

    pub fn group(&self, def: &SettingDef) -> &'static str {
        self.lang.pick(def.group_en, def.group_zh)
    }

    pub fn option_label(&self, id: &'static str) -> &'static str {
        match id {
            "lang_en" => self.lang.pick("English", "English"),
            "lang_zh" => self.lang.pick("中文", "中文"),
            "opt_solid" => self.lang.pick("Solid", "实心"),
            "opt_gradient" => self.lang.pick("Gradient", "渐变"),
            "opt_outline" => self.lang.pick("Outline", "描边"),
            "opt_shadow" => self.lang.pick("Shadow", "阴影"),
            "opt_glow" => self.lang.pick("Glow", "发光"),
            _ => id,
        }
    }

    pub fn value_label(&self, def: &SettingDef) -> String {
        let Some(value) = self.values.get(def.id) else {
            return String::new();
        };
        match (&def.kind, value) {
            (Kind::Toggle, Value::Bool(on)) => self
                .lang
                .pick(
                    if *on { "On" } else { "Off" },
                    if *on { "开" } else { "关" },
                )
                .to_string(),
            (Kind::Radio(options), Value::Int(index)) => options
                .get(*index as usize)
                .map(|(id, _)| self.option_label(id).to_string())
                .unwrap_or_else(|| format!("#{index}")),
            (Kind::Slider { scale, unit, .. }, Value::Int(value)) => {
                let mut number = format_number(*value, *scale);
                if !unit.is_empty() {
                    number.push_str(unit);
                }
                number
            }
            (Kind::Color, Value::Color(color)) => format!("#{color:08X}"),
            (Kind::Key, Value::Key(Some(chord))) => chord.name(),
            (Kind::Key, Value::Key(None)) if def.id == "secondKey" => {
                DEFAULT_OVERLAY_KEY_LABEL.to_string()
            }
            (Kind::Key, Value::Key(None)) => self.lang.pick("Unbound", "未绑定").to_string(),
            (Kind::Text { .. }, Value::Text(text)) => text.clone(),
            (Kind::Button, Value::Int(presses)) => format!("{presses}"),
            (_, Value::Int(value)) => value.to_string(),
            (_, Value::Multi(bits)) => format!("{bits:#x}"),
            _ => String::new(),
        }
    }

    pub fn set(&mut self, id: &str, value: Value) -> Result<(), String> {
        if let Some(reason) = self.read_only() {
            return Err(reason.to_string());
        }
        let def = self
            .def(id)
            .ok_or_else(|| format!("Unknown setting: {id}"))?;
        if let Some((en, zh)) = def.unavailable {
            return Err(self.lang.pick(en, zh).to_string());
        }
        validate(def, &value, self.lang)?;
        if self.values.get(id) == Some(&value) {
            self.errors.remove(id);
            return Ok(());
        }
        self.values.insert(def.id, value);
        self.errors.remove(id);
        self.revision += 1;
        Ok(())
    }

    pub fn set_error(&mut self, id: &'static str, error: Option<String>) {
        if let Some(error) = error {
            self.errors.insert(id, error);
        } else {
            self.errors.remove(id);
        }
    }

    pub fn reset(&mut self) -> Result<(), String> {
        if let Some(reason) = self.read_only() {
            return Err(reason.to_string());
        }
        for def in &self.defs {
            if def.kind != Kind::Button {
                self.values.insert(def.id, def.default.clone());
            }
        }
        self.errors.clear();
        self.revision += 1;
        Ok(())
    }

    pub fn save_text(&self) -> String {
        let mut out = String::from("nocturne-ui 1\n");
        for def in &self.defs {
            if let Some(value) = self.values.get(def.id) {
                out.push_str(def.id);
                out.push(' ');
                out.push_str(&value.config());
                out.push('\n');
            }
        }
        out
    }

    pub fn load_text_compat(&mut self, text: &str) -> Result<Vec<String>, String> {
        self.load_warnings.clear();
        let mut kept = String::new();
        let mut warnings = Vec::new();
        for (index, line) in text.lines().enumerate() {
            if index == 0 || line.trim().is_empty() || line.trim_start().starts_with('#') {
                kept.push_str(line);
                kept.push('\n');
                continue;
            }
            let id = line.trim().split(' ').next().unwrap_or("");
            if self.def(id).is_some() {
                kept.push_str(line);
                kept.push('\n');
            } else {
                warnings.push(format!("Line {}: unknown setting {} ignored", index + 1, id));
            }
        }
        self.load_text(&kept)?;
        self.load_warnings = warnings.clone();
        Ok(warnings)
    }

    pub fn load_text(&mut self, text: &str) -> Result<(), String> {
        if text.trim().is_empty() {
            return Err("Empty configuration; read only".into());
        }
        let mut lines = text.lines();
        let header = lines.next().unwrap_or_default().trim();
        if header != "nocturne-ui 1" {
            return Err(format!("Unsupported configuration header: {header}"));
        }
        let mut seen = BTreeSet::new();
        let mut values = self.values.clone();
        let mut count = 0usize;
        for (number, line) in lines.enumerate() {
            let line = line.trim();
            if line.is_empty() || line.starts_with('#') {
                continue;
            }
            let (id, raw) = line
                .split_once(' ')
                .ok_or_else(|| format!("Line {}: missing value", number + 2))?;
            let def = self
                .def(id)
                .ok_or_else(|| format!("Line {}: unknown setting {id}", number + 2))?;
            if !seen.insert(id) {
                return Err(format!("Line {}: duplicate setting {id}", number + 2));
            }
            let value = parse_value(def, raw.trim())
                .map_err(|error| format!("Line {}: {error}", number + 2))?;
            validate(def, &value, self.lang)?;
            values.insert(def.id, value);
            count += 1;
        }
        if count == 0 {
            return Err("Configuration has no settings; read only".into());
        }
        self.values = values;
        self.errors.clear();
        self.load_warnings.clear();
        self.revision += 1;
        Ok(())
    }
}

fn parse_value(def: &SettingDef, raw: &str) -> Result<Value, String> {
    match def.kind {
        Kind::Toggle | Kind::Button => match raw {
            "true" => Ok(Value::Bool(true)),
            "false" => Ok(Value::Bool(false)),
            _ => raw
                .parse::<i64>()
                .map(Value::Int)
                .map_err(|_| format!("Invalid integer for {}", def.id)),
        },
        Kind::Radio(_) | Kind::Slider { .. } => raw
            .parse::<i64>()
            .map(Value::Int)
            .map_err(|_| format!("Invalid integer for {}", def.id)),
        Kind::Multi(_) => raw
            .parse::<u8>()
            .map(Value::Multi)
            .map_err(|_| format!("Invalid bit mask for {}", def.id)),
        Kind::Color => {
            let hex = raw.strip_prefix('#').unwrap_or(raw);
            u32::from_str_radix(hex, 16)
                .map(Value::Color)
                .map_err(|_| format!("Invalid color for {}", def.id))
        }
        Kind::Key => {
            if raw == "none" {
                Ok(Value::Key(None))
            } else {
                Chord::parse(raw).map(|chord| Value::Key(Some(chord)))
            }
        }
        Kind::Text { .. } => {
            let raw = raw.trim();
            if !(raw.starts_with('"') && raw.ends_with('"') && raw.len() >= 2) {
                return Err(format!("Text value must be quoted for {}", def.id));
            }
            unquote(&raw[1..raw.len() - 1])
                .map(Value::Text)
                .map_err(|error| format!("{error} for {}", def.id))
        }
    }
}

fn unquote(raw: &str) -> Result<String, String> {
    let mut out = String::new();
    let mut chars = raw.chars();
    while let Some(ch) = chars.next() {
        match ch {
            '\\' => match chars.next() {
                Some('"') => out.push('"'),
                Some('\\') => out.push('\\'),
                Some('n') => out.push('\n'),
                Some('r') => out.push('\r'),
                Some('t') => out.push('\t'),
                Some('u') => {
                    if chars.next() != Some('{') {
                        return Err("Malformed unicode escape".into());
                    }
                    let mut digits = String::new();
                    loop {
                        match chars.next() {
                            Some('}') => break,
                            Some(ch) if ch.is_ascii_hexdigit() && digits.len() < 6 => {
                                digits.push(ch)
                            }
                            _ => return Err("Malformed unicode escape".into()),
                        }
                    }
                    let code = u32::from_str_radix(&digits, 16)
                        .map_err(|_| "Malformed unicode escape".to_string())?;
                    out.push(
                        char::from_u32(code).ok_or_else(|| "Invalid unicode escape".to_string())?,
                    );
                }
                _ => return Err("Unknown escape sequence".into()),
            },
            ch => out.push(ch),
        }
    }
    Ok(out)
}

fn validate(def: &SettingDef, value: &Value, lang: Lang) -> Result<(), String> {
    match (&def.kind, value) {
        (Kind::Toggle | Kind::Button, Value::Bool(_) | Value::Int(_)) => Ok(()),
        (Kind::Radio(options), Value::Int(index)) => {
            if (0..options.len() as i64).contains(index) {
                Ok(())
            } else {
                Err(format!("Choice out of range: {index}"))
            }
        }
        (Kind::Multi(options), Value::Multi(bits)) => {
            let mask = if options.len() >= 8 {
                0xff
            } else {
                (1u8 << options.len()) - 1
            };
            if *bits & !mask == 0 {
                Ok(())
            } else {
                Err(format!("Unknown option bits: {bits:#x}"))
            }
        }
        (Kind::Slider { min, max, step, .. }, Value::Int(value)) => {
            if !(*min..=*max).contains(value) {
                Err(format!("Value out of range: {value} ({min}..{max})"))
            } else if (*value - *min) % *step != 0 {
                Err(format!("Value is not on a step of {step}: {value}"))
            } else {
                Ok(())
            }
        }
        (Kind::Color, Value::Color(_)) => Ok(()),
        (Kind::Key, Value::Key(_)) => Ok(()),
        (Kind::Text { max_chars }, Value::Text(text)) => {
            let length = text.chars().count();
            if length == 0 {
                Err(lang.pick("Name cannot be empty", "名称不能为空").into())
            } else if length > *max_chars {
                Err(format!(
                    "{} {length}/{max_chars}",
                    lang.pick("Text too long:", "文本过长：")
                ))
            } else {
                Ok(())
            }
        }
        _ => Err("Value type does not match the control".into()),
    }
}

pub fn format_number(value: i64, scale: i64) -> String {
    if scale <= 1 {
        return value.to_string();
    }
    let sign = if value < 0 { "-" } else { "" };
    let value = value.abs();
    let whole = value / scale;
    let fraction = value % scale;
    let width = scale.ilog10() as usize;
    format!("{sign}{whole}.{fraction:0width$}")
}

pub fn overlay_key_label(store: &Store) -> String {
    match store.get("secondKey") {
        Some(Value::Key(Some(chord))) => chord.name(),
        _ => DEFAULT_OVERLAY_KEY_LABEL.to_string(),
    }
}

pub fn overlay_key_token(store: &Store) -> String {
    match store.get("secondKey") {
        Some(Value::Key(Some(chord))) => chord.name(),
        _ => DEFAULT_OVERLAY_KEY_TOKEN.to_string(),
    }
}

pub fn demo_defs() -> Vec<SettingDef> {
    use Kind::*;
    let mut defs = vec![
        SettingDef {
            id: "names",
            group_en: "Rendering",
            group_zh: "渲染",
            name_en: "Name tags",
            name_zh: "名称标签",
            kind: Toggle,
            default: Value::Bool(true),
            unavailable: None,
        },
        SettingDef {
            id: "nameScale",
            group_en: "Rendering",
            group_zh: "渲染",
            name_en: "Name size",
            name_zh: "名称字号",
            kind: Slider {
                min: 50,
                max: 200,
                step: 5,
                scale: 1,
                unit: "%",
            },
            default: Value::Int(125),
            unavailable: None,
        },
        SettingDef {
            id: "frameStyle",
            group_en: "Rendering",
            group_zh: "渲染",
            name_en: "Frame style",
            name_zh: "边框样式",
            kind: Radio(&[("opt_solid", ""), ("opt_gradient", ""), ("opt_outline", "")]),
            default: Value::Int(0),
            unavailable: None,
        },
        SettingDef {
            id: "frameParts",
            group_en: "Rendering",
            group_zh: "渲染",
            name_en: "Frame parts",
            name_zh: "边框部位",
            kind: Multi(&[("opt_solid", ""), ("opt_shadow", ""), ("opt_glow", "")]),
            default: Value::Multi(0b001),
            unavailable: None,
        },
        SettingDef {
            id: "panelOpacity",
            group_en: "Appearance",
            group_zh: "外观",
            name_en: "Panel opacity",
            name_zh: "面板不透明度",
            kind: Slider {
                min: 0,
                max: 100,
                step: 10,
                scale: 100,
                unit: "",
            },
            default: Value::Int(100),
            unavailable: None,
        },
        SettingDef {
            id: "accent",
            group_en: "Appearance",
            group_zh: "外观",
            name_en: "Accent color",
            name_zh: "强调色",
            kind: Color,
            default: Value::Color(0xFFFF_615A),
            unavailable: None,
        },
        SettingDef {
            id: "toggleKey",
            group_en: "Input",
            group_zh: "输入",
            name_en: "Toggle key",
            name_zh: "开关快捷键",
            kind: Key,
            default: Value::Key(Some(Chord {
                key: "F8".into(),
                ctrl: false,
                shift: false,
                alt: false,
            })),
            unavailable: None,
        },
        SettingDef {
            id: "secondKey",
            group_en: "Input",
            group_zh: "输入",
            name_en: "Overlay key",
            name_zh: "覆盖界面键",
            kind: Key,
            default: Value::Key(None),
            unavailable: None,
        },
        SettingDef {
            id: "displayName",
            group_en: "Profile",
            group_zh: "档案",
            name_en: "Display name",
            name_zh: "显示名称",
            kind: Text { max_chars: 12 },
            default: Value::Text("Nocturne".into()),
            unavailable: None,
        },
        SettingDef {
            id: "serverOnly",
            group_en: "Profile",
            group_zh: "档案",
            name_en: "Server profile",
            name_zh: "服务器档案",
            kind: Toggle,
            default: Value::Bool(false),
            unavailable: Some(("Requires a joined world", "需要进入世界后才可用")),
        },
        SettingDef {
            id: "resetButton",
            group_en: "Profile",
            group_zh: "档案",
            name_en: "Restore defaults",
            name_zh: "恢复默认",
            kind: Button,
            default: Value::Int(0),
            unavailable: None,
        },
    ];
    defs.extend([
        item(
            "tracers",
            "Rendering",
            "渲染",
            "Tracers",
            "追踪线",
            Toggle,
            Value::Bool(false),
        ),
        item(
            "tracerWidth",
            "Rendering",
            "渲染",
            "Tracer width",
            "追踪线宽度",
            Slider {
                min: 10,
                max: 80,
                step: 5,
                scale: 1,
                unit: "px",
            },
            Value::Int(30),
        ),
        item(
            "glow",
            "Rendering",
            "渲染",
            "Glow color",
            "发光颜色",
            Color,
            Value::Color(0xFF44_88FF),
        ),
        item(
            "hideBehindWalls",
            "Rendering",
            "渲染",
            "Hide behind walls",
            "墙后隐藏",
            Toggle,
            Value::Bool(false),
        ),
        item(
            "corner",
            "Appearance",
            "外观",
            "Corner radius",
            "圆角半径",
            Slider {
                min: 0,
                max: 12,
                step: 1,
                scale: 1,
                unit: "px",
            },
            Value::Int(4),
        ),
        item(
            "background",
            "Appearance",
            "外观",
            "Background",
            "背景颜色",
            Color,
            Value::Color(0xFF15_1515),
        ),
        item(
            "hudTarget",
            "HUD",
            "HUD",
            "Target HUD",
            "目标 HUD",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "hudArrayList",
            "HUD",
            "HUD",
            "ArrayList",
            "模块列表",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "hudKeybinds",
            "HUD",
            "HUD",
            "Keybinds",
            "快捷键 HUD",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "hudKeystrokes",
            "HUD",
            "HUD",
            "Keystrokes",
            "按键显示",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "hudPotions",
            "HUD",
            "HUD",
            "Potions",
            "药水效果",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "hudNotifications",
            "HUD",
            "HUD",
            "Notifications",
            "通知",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "hudInventory",
            "HUD",
            "HUD",
            "Inventory HUD",
            "背包 HUD",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "espDistance",
            "World",
            "世界",
            "ESP distance",
            "ESP 距离",
            Slider {
                min: 8,
                max: 64,
                step: 4,
                scale: 1,
                unit: "m",
            },
            Value::Int(32),
        ),
        item(
            "worldEsp",
            "World",
            "世界",
            "Visible boxes",
            "可见框",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "worldTraj",
            "World",
            "世界",
            "Trajectories",
            "投掷物预览",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "worldOre",
            "World",
            "世界",
            "Visible ores",
            "可见矿物",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "killAura",
            "Combat",
            "战斗",
            "Kill Aura",
            "杀戮光环",
            Toggle,
            Value::Bool(false),
        ),
        item(
            "killAuraRange",
            "Combat",
            "战斗",
            "Aura range",
            "光环距离",
            Slider {
                min: 1,
                max: 8,
                step: 1,
                scale: 1,
                unit: "m",
            },
            Value::Int(4),
        ),
        item(
            "killAuraCps",
            "Combat",
            "战斗",
            "Clicks per second",
            "每秒点击",
            Slider {
                min: 1,
                max: 20,
                step: 1,
                scale: 1,
                unit: "",
            },
            Value::Int(12),
        ),
        item(
            "killAuraPlayers",
            "Combat",
            "战斗",
            "Target players",
            "目标玩家",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "killAuraMobs",
            "Combat",
            "战斗",
            "Target mobs",
            "目标怪物",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "killAuraAnimals",
            "Combat",
            "战斗",
            "Target animals",
            "目标动物",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "killAuraVillagers",
            "Combat",
            "战斗",
            "Target villagers",
            "目标村民",
            Toggle,
            Value::Bool(false),
        ),
        item(
            "killAuraEsp",
            "Combat",
            "战斗",
            "Aura ESP",
            "光环 ESP",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "scaffold",
            "Movement",
            "移动",
            "Scaffold",
            "自动搭路",
            Toggle,
            Value::Bool(false),
        ),
        item(
            "scaffoldDelay",
            "Movement",
            "移动",
            "Scaffold delay",
            "搭路延迟",
            Slider {
                min: 0,
                max: 10,
                step: 1,
                scale: 1,
                unit: "t",
            },
            Value::Int(1),
        ),
        item(
            "stealer",
            "Player",
            "玩家",
            "Chest stealer",
            "自动取物",
            Toggle,
            Value::Bool(false),
        ),
        item(
            "stealerEnderChest",
            "Player",
            "玩家",
            "Include ender chests",
            "包含末影箱",
            Toggle,
            Value::Bool(false),
        ),
        item(
            "invManager",
            "Player",
            "玩家",
            "Inventory manager",
            "背包整理",
            Toggle,
            Value::Bool(false),
        ),
        item(
            "invManagerDelay",
            "Player",
            "玩家",
            "Inventory delay",
            "整理延迟",
            Slider {
                min: 20,
                max: 500,
                step: 5,
                scale: 1,
                unit: "ms",
            },
            Value::Int(95),
        ),
        item(
            "blockEsp",
            "World",
            "世界",
            "Block ESP",
            "方块透视",
            Toggle,
            Value::Bool(false),
        ),
        item(
            "chestEsp",
            "World",
            "世界",
            "Chest ESP",
            "箱子透视",
            Toggle,
            Value::Bool(false),
        ),
        item(
            "fullbright",
            "World",
            "世界",
            "Fullbright",
            "夜视",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "noWeather",
            "World",
            "世界",
            "No weather",
            "关闭天气",
            Toggle,
            Value::Bool(false),
        ),
        item(
            "panicKey",
            "Input",
            "输入",
            "Panic key",
            "紧急关闭键",
            Key,
            Value::Key(Some(Chord {
                key: "End".into(),
                ctrl: false,
                shift: false,
                alt: false,
            })),
        ),
        item(
            "searchKey",
            "Input",
            "输入",
            "Search key",
            "搜索键",
            Key,
            Value::Key(Some(Chord {
                key: "F3".into(),
                ctrl: false,
                shift: false,
                alt: false,
            })),
        ),
        item(
            "autoSprint",
            "Movement",
            "移动",
            "Auto sprint",
            "自动疾跑",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "airJump",
            "Movement",
            "移动",
            "Air jump",
            "空中跳跃",
            Toggle,
            Value::Bool(false),
        ),
        item(
            "speedLimit",
            "Movement",
            "移动",
            "Speed limit",
            "速度上限",
            Slider {
                min: 100,
                max: 1000,
                step: 50,
                scale: 1,
                unit: "",
            },
            Value::Int(500),
        ),
        item(
            "smartMove",
            "Movement",
            "移动",
            "Smart move",
            "智能移动",
            Toggle,
            Value::Bool(true),
        ),
        item(
            "langTag",
            "Profile",
            "档案",
            "Language tag",
            "语言标签",
            Text { max_chars: 8 },
            Value::Text("EN".into()),
        ),
        item(
            "showBadge",
            "Profile",
            "档案",
            "Show badge",
            "显示徽章",
            Toggle,
            Value::Bool(true),
        ),
    ]);
    defs.retain(|def| {
        HOST_SETTINGS.contains(&def.id)
            || matches!(
                def.id,
                "frameStyle" | "frameParts" | "accent" | "secondKey" | "resetButton"
            )
    });
    defs
}

fn item(
    id: &'static str,
    group_en: &'static str,
    group_zh: &'static str,
    name_en: &'static str,
    name_zh: &'static str,
    kind: Kind,
    default: Value,
) -> SettingDef {
    SettingDef {
        id,
        group_en,
        group_zh,
        name_en,
        name_zh,
        kind,
        default,
        unavailable: None,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn definitions_are_unique_and_typed() {
        let store = Store::demo(Lang::En);
        let mut ids = BTreeSet::new();
        for def in store.defs() {
            assert!(ids.insert(def.id), "duplicate {}", def.id);
            validate(def, &def.default, Lang::En).unwrap_or_else(|e| panic!("{}: {e}", def.id));
        }
    }

    #[test]
    fn kill_aura_villagers_setting_is_exposed_and_defaults_false() {
        assert!(HOST_SETTINGS.contains(&"killAuraVillagers"));
        let mut store = Store::demo(Lang::En);
        let def = store
            .def("killAuraVillagers")
            .expect("killAuraVillagers must remain visible through defs.retain");
        assert_eq!(def.name_en, "Target villagers");
        assert_eq!(def.name_zh, "目标村民");
        assert_eq!(store.get("killAuraVillagers"), Some(&Value::Bool(false)));
        store.set("killAuraVillagers", Value::Bool(true)).unwrap();
        let text = store.save_text();
        assert!(text.contains("killAuraVillagers true\n"), "{text}");
        let mut loaded = Store::demo(Lang::En);
        loaded.load_text(&text).unwrap();
        assert_eq!(loaded.get("killAuraVillagers"), Some(&Value::Bool(true)));
        let zh = Store::demo(Lang::Zh);
        assert_eq!(zh.def("killAuraVillagers").unwrap().name_zh, "目标村民");
    }

    #[test]
    fn invalid_values_do_not_change_revision() {
        let mut store = Store::demo(Lang::En);
        let revision = store.revision();
        assert!(store.set("nameScale", Value::Int(201)).is_err());
        assert!(store.set("frameStyle", Value::Int(3)).is_err());
        assert!(store.set("frameParts", Value::Multi(0b1000)).is_err());
        assert!(store.set("killAuraRange", Value::Int(9)).is_err());
        assert_eq!(store.revision(), revision);
        assert_eq!(store.get("nameScale"), Some(&Value::Int(125)));
    }

    #[test]
    fn valid_change_bumps_revision_and_round_trips() {
        let mut store = Store::demo(Lang::En);
        store.set("accent", Value::Color(0x11223344)).unwrap();
        store.set("nameScale", Value::Int(150)).unwrap();
        store.set("secondKey", Value::Key(None)).unwrap();
        let text = store.save_text();
        let mut loaded = Store::demo(Lang::En);
        loaded.load_text(&text).unwrap();
        for def in store.defs() {
            assert_eq!(loaded.get(def.id), store.get(def.id), "{}", def.id);
        }
    }

    #[test]
    fn bad_configs_are_rejected() {
        let mut store = Store::demo(Lang::En);
        for text in [
            "",
            "nocturne-ui 2\nnames true\n",
            "nocturne-ui 1\nnames true\nnames false\n",
            "nocturne-ui 1\nunknown true\n",
            "nocturne-ui 1\nnameScale 201\n",
            "nocturne-ui 1\nsecondKey Hyper+Q\n",
        ] {
            assert!(store.load_text(text).is_err(), "{text:?}");
        }
        assert_eq!(store.get("names"), Some(&Value::Bool(true)));
    }

    #[test]
    fn overlay_key_default_matches_effective_fallback() {
        let store = Store::demo(Lang::En);
        let def = store.def("secondKey").unwrap();
        assert_eq!(store.get("secondKey"), Some(&Value::Key(None)));
        assert_eq!(store.value_label(def), DEFAULT_OVERLAY_KEY_LABEL);
        assert_eq!(overlay_key_label(&store), DEFAULT_OVERLAY_KEY_LABEL);
        assert_eq!(overlay_key_token(&store), DEFAULT_OVERLAY_KEY_TOKEN);
        let zh = Store::demo(Lang::Zh);
        assert_eq!(
            zh.value_label(zh.def("secondKey").unwrap()),
            DEFAULT_OVERLAY_KEY_LABEL
        );

        let mut legacy = Store::demo(Lang::En);
        legacy
            .load_text("nocturne-ui 1\nnames true\nsecondKey none\n")
            .unwrap();
        assert_eq!(legacy.get("secondKey"), Some(&Value::Key(None)));
        assert_eq!(
            legacy.value_label(legacy.def("secondKey").unwrap()),
            DEFAULT_OVERLAY_KEY_LABEL
        );
        assert_eq!(overlay_key_token(&legacy), DEFAULT_OVERLAY_KEY_TOKEN);
    }

    #[test]
    fn overlay_key_token_preserves_modifiers() {
        let mut store = Store::demo(Lang::En);
        store
            .load_text("nocturne-ui 1\nsecondKey Ctrl+Shift+Q\n")
            .unwrap();
        let def = store.def("secondKey").unwrap();
        assert_eq!(store.value_label(def), "Ctrl+Shift+Q");
        assert_eq!(overlay_key_label(&store), "Ctrl+Shift+Q");
        assert_eq!(overlay_key_token(&store), "Ctrl+Shift+Q");

        store
            .load_text("nocturne-ui 1\nsecondKey Shift+F8\n")
            .unwrap();
        assert_eq!(overlay_key_label(&store), "Shift+F8");
        assert_eq!(overlay_key_token(&store), "Shift+F8");

        let mut default = Store::demo(Lang::En);
        assert_eq!(overlay_key_token(&default), DEFAULT_OVERLAY_KEY_TOKEN);
        default
            .load_text("nocturne-ui 1\nsecondKey none\n")
            .unwrap();
        assert_eq!(overlay_key_token(&default), DEFAULT_OVERLAY_KEY_TOKEN);

        let chord = Chord::parse("Shift+Ctrl+Alt+Q").unwrap();
        assert_eq!(chord.name(), "Ctrl+Alt+Shift+Q");
    }

    #[test]
    fn compat_load_reports_unknown_settings() {
        let mut store = Store::demo(Lang::En);
        let warnings = store
            .load_text_compat("nocturne-ui 1\nnames false\nlegacyField 1\nsecondKey F8\n")
            .unwrap();
        assert_eq!(warnings.len(), 1);
        assert!(warnings[0].contains("Line 3"), "{}", warnings[0]);
        assert!(warnings[0].contains("legacyField"), "{}", warnings[0]);
        assert_eq!(store.get("names"), Some(&Value::Bool(false)));
        assert_eq!(store.get("secondKey").map(|value| value.config()), Some("F8".into()));
        assert_eq!(store.load_warnings(), warnings.as_slice());
    }

    #[test]
    fn slider_steps_and_display() {
        let mut store = Store::demo(Lang::En);
        assert!(store.set("nameScale", Value::Int(127)).is_err());
        assert!(store.set("nameScale", Value::Int(125)).is_ok());
        assert_eq!(format_number(125, 1), "125");
        assert_eq!(format_number(1, 10), "0.1");
        assert_eq!(format_number(-25, 10), "-2.5");
    }
}
