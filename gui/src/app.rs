use crate::{
    anim::Anim,
    bridge::{Bridge, HostStatus},
    config::ConfigFile,
    keys::KeyState,
    layout::{PanelState, UiLayout, UiStore},
    menu,
    settings::{Chord, Kind, Store, Value},
    theme::Shell,
};
use eframe::egui;
use std::{collections::BTreeMap, path::PathBuf, sync::Arc, time::Duration};

pub struct TextDraft {
    pub text: String,
    pub original: String,
}

impl TextDraft {
    pub fn new(text: String) -> Self {
        Self {
            text: text.clone(),
            original: text,
        }
    }
}

pub struct UiState {
    pub shell: Shell,
    pub recording: Option<&'static str>,
    pub texts: BTreeMap<&'static str, TextDraft>,
    pub color_open: Option<&'static str>,
    pub reset_requested: bool,
    pub anim: Anim,
    pub text_focus: Option<&'static str>,
    pub ime_composing: bool,
    pub category: usize,
    pub status: String,
    pub status_color: egui::Color32,
    pub slider_drag: Option<(&'static str, i64, i64)>,
    pub search: String,
    pub selected_item: Option<&'static str>,
    pub panels: BTreeMap<String, PanelState>,
    pub panel_order: Vec<String>,
    pub ui_dirty: bool,
    pub transparent: bool,
}

impl UiState {
    fn new() -> Self {
        Self {
            shell: Shell::Fatality,
            recording: None,
            texts: BTreeMap::new(),
            color_open: None,
            reset_requested: false,
            anim: Anim::new(0.0, 160.0, true),
            text_focus: None,
            ime_composing: false,
            category: 0,
            status: String::new(),
            status_color: crate::theme::palette(Shell::Fatality).text_muted,
            slider_drag: None,
            search: String::new(),
            selected_item: None,
            panels: BTreeMap::new(),
            panel_order: Vec::new(),
            ui_dirty: false,
            transparent: false,
        }
    }
}

pub struct App {
    store: Store,
    config: ConfigFile,
    ui_store: UiStore,
    state: UiState,
    saved_revision: u64,
    save_error: Option<String>,
    read_only: Option<String>,
    config_warnings: Vec<String>,
    bridge: Option<Bridge>,
    overlay: bool,
    overlay_visible: bool,
    overlay_had_focus: bool,
    overlay_shift_seen: bool,
    overlay_initialized: bool,
    keys: Option<KeyState>,
    host_status: Option<HostStatus>,
    host_error: Option<String>,
}

impl App {
    fn new(config: ConfigFile, ui_store: UiStore, overlay: bool) -> Self {
        let (store, _error) = config.load();
        let saved_revision = store.revision();
        let read_only = store.read_only().map(str::to_string);
        let config_warnings = store.load_warnings().to_vec();
        for warning in &config_warnings {
            eprintln!("Nocturne: {warning}");
        }
        let layout = ui_store.load();
        let mut state = UiState::new();
        if layout.shell == "Dropdown" {
            state.shell = Shell::Dropdown;
        }
        state.category = layout.category;
        state.panels = layout.panels;
        state.panel_order = layout.order;
        state.transparent = overlay;
        let bridge = Bridge::from_env();
        // 覆盖模式初始始终隐藏，等待宿主新的 hold 事件。
        // Overlay mode always starts hidden and waits for a fresh hold event from the host.
        let overlay_visible = !overlay;
        Self {
            store,
            config,
            ui_store,
            state,
            saved_revision,
            save_error: None,
            read_only,
            config_warnings,
            bridge,
            overlay,
            overlay_visible,
            overlay_had_focus: false,
            overlay_shift_seen: false,
            overlay_initialized: false,
            keys: if overlay { KeyState::new() } else { None },
            host_status: None,
            host_error: None,
        }
    }

    fn poll_bridge(&mut self) {
        let key_token = crate::settings::overlay_key_token(&self.store);
        if self.overlay
            && let Some(keys) = &mut self.keys
        {
            keys.set_key(&key_token);
        }
        let Some(bridge) = &mut self.bridge else {
            return;
        };
        if let Err(error) = bridge.publish_key(&key_token) {
            self.host_error = Some(format!("Save or sync failed: {error}"));
        }
        let values: Vec<(String, String)> = crate::settings::HOST_SETTINGS
            .iter()
            .filter_map(|id| {
                self.store
                    .get(id)
                    .map(|value| ((*id).to_string(), value.config()))
            })
            .collect();
        match bridge.update(&values) {
            Ok(Some(status)) => {
                self.host_status = Some(status);
                self.host_error = None;
            }
            Ok(None) => {}
            Err(error) => self.host_error = Some(format!("Save or sync failed: {error}")),
        }
    }

    fn show_overlay(&mut self, ctx: &egui::Context) {
        if self.overlay_visible {
            return;
        }
        self.overlay_visible = true;
        self.overlay_had_focus = false;
        self.overlay_shift_seen = true;
        ctx.send_viewport_cmd(egui::ViewportCommand::Visible(true));
        ctx.send_viewport_cmd(egui::ViewportCommand::Focus);
        ctx.request_repaint();
    }

    fn hide_overlay(&mut self, ctx: &egui::Context) {
        self.state.recording = None;
        self.state.color_open = None;
        self.state.slider_drag = None;
        self.state.text_focus = None;
        self.state.ime_composing = false;
        self.state.texts.clear();
        self.overlay_had_focus = false;
        self.overlay_shift_seen = false;
        if self.overlay_visible {
            self.overlay_visible = false;
            ctx.send_viewport_cmd(egui::ViewportCommand::Visible(false));
        }
        ctx.request_repaint();
    }

    fn handle_overlay(&mut self, ctx: &egui::Context) {
        if !self.overlay {
            return;
        }
        if !self.overlay_initialized {
            self.overlay_initialized = true;
            ctx.send_viewport_cmd(egui::ViewportCommand::Visible(self.overlay_visible));
            if self.overlay_visible {
                ctx.send_viewport_cmd(egui::ViewportCommand::Focus);
            }
            ctx.request_repaint();
        }
        if let Some(opened) = self.bridge.as_mut().and_then(Bridge::hold_event) {
            if opened {
                self.show_overlay(ctx);
            } else {
                self.hide_overlay(ctx);
            }
        }
        if ctx.input(|input| input.viewport().close_requested()) {
            ctx.send_viewport_cmd(egui::ViewportCommand::CancelClose);
            self.hide_overlay(ctx);
            return;
        }
        if !self.overlay_visible {
            return;
        }
        let focused = ctx.input(|input| input.viewport().focused);
        if std::env::var_os("NOCTURNE_GUI_TRACE").is_some() {
            eprintln!(
                "overlay focus={focused:?} x11_shift={} seen={} visible={} key={:?}",
                self.keys.as_ref().is_some_and(KeyState::pressed),
                self.overlay_shift_seen,
                self.overlay_visible,
                self.keys.as_ref().map(KeyState::debug)
            );
        }
        if focused == Some(true) {
            self.overlay_had_focus = true;
        } else if focused == Some(false) && self.overlay_had_focus {
            self.hide_overlay(ctx);
            return;
        }
        let shift_down = ctx.input(|input| input.modifiers.shift)
            || self.keys.as_ref().is_some_and(KeyState::pressed);
        if shift_down {
            self.overlay_shift_seen = true;
        } else if self.overlay_shift_seen {
            self.hide_overlay(ctx);
            return;
        }
        if ctx.input(|input| input.key_pressed(egui::Key::Escape)) {
            self.hide_overlay(ctx);
        }
    }

    fn save(&mut self) {
        if self.read_only.is_some() {
            return;
        }
        match self.config.save(&self.store) {
            Ok(()) => {
                self.saved_revision = self.store.revision();
                self.save_error = None;
                self.config_warnings.clear();
            }
            Err(error) => self.save_error = Some(format!("Save failed: {error}")),
        }
    }

    fn capture_keys(&mut self, ctx: &egui::Context, events: &[egui::Event]) {
        let Some(target) = self.state.recording else {
            return;
        };
        for event in events {
            let egui::Event::Key {
                key,
                pressed: true,
                modifiers,
                repeat: false,
                ..
            } = event
            else {
                continue;
            };
            if *key == egui::Key::Escape {
                self.store.set_error(target, None);
                self.state.recording = None;
                return;
            }
            if matches!(*key, egui::Key::Backspace | egui::Key::Delete) {
                if let Err(error) = self.store.set(target, Value::Key(None)) {
                    self.store.set_error(target, Some(error));
                }
                self.state.recording = None;
                return;
            }
            let chord = Chord {
                key: format!("{key:?}"),
                ctrl: modifiers.ctrl,
                shift: modifiers.shift,
                alt: modifiers.alt,
            };
            for def in self.store.defs() {
                if def.id != target
                    && matches!(def.kind, Kind::Key)
                    && let Some(Value::Key(Some(existing))) = self.store.get(def.id)
                    && *existing == chord
                {
                    let error = format!(
                        "{} {}",
                        self.store.lang().pick("Conflict with", "与以下冲突："),
                        self.store.title(def)
                    );
                    self.store.set_error(target, Some(error));
                    self.state.recording = None;
                    return;
                }
            }
            match self.store.set(target, Value::Key(Some(chord))) {
                Ok(()) => {
                    self.store.set_error(target, None);
                }
                Err(error) => {
                    self.store.set_error(target, Some(error));
                }
            }
            self.state.recording = None;
            ctx.request_repaint();
            return;
        }
    }

    fn handle_input(&mut self, ctx: &egui::Context) {
        let events = ctx.input(|input| input.events.clone());
        ctx.input_mut(|input| {
            for event in &mut input.events {
                if let egui::Event::Ime(ime) = event {
                    match ime {
                        egui::ImeEvent::Preedit(text) => {
                            self.state.ime_composing = !text.is_empty();
                        }
                        egui::ImeEvent::Commit(text) => {
                            let text = text.clone();
                            if !self.state.ime_composing && !text.is_empty() {
                                // XIM reports over-the-spot commits without a preedit
                                // event; egui's TextEdit drops these. Feed them as text.
                                *event = egui::Event::Text(text);
                            }
                            self.state.ime_composing = false;
                        }
                        egui::ImeEvent::Disabled => self.state.ime_composing = false,
                        _ => {}
                    }
                }
            }
        });
        self.capture_keys(ctx, &events);
        if self.state.recording.is_some() {
            ctx.request_repaint();
            return;
        }
        let _ = ctx;
    }

    fn status_text(&self) -> (String, egui::Color32) {
        let palette = crate::theme::palette(self.state.shell);
        let lang = self.store.lang();
        if let Some(error) = &self.read_only {
            return (
                format!("{} · {error}", lang.pick("Read only", "只读")),
                palette.danger,
            );
        }
        if let Some(error) = &self.save_error {
            return (error.clone(), palette.danger);
        }
        if let Some(error) = &self.host_error {
            return (error.clone(), palette.danger);
        }
        if let Some(warning) = self.config_warnings.first() {
            let extra = if self.config_warnings.len() > 1 {
                format!(" (+{})", self.config_warnings.len() - 1)
            } else {
                String::new()
            };
            return (
                format!(
                    "{} · {}{}",
                    lang.pick("Config warning", "配置警告"),
                    warning,
                    extra
                ),
                palette.warn,
            );
        }
        if let Some(status) = self.host_status {
            let color = match status {
                HostStatus::Active => palette.accent,
                HostStatus::Failed | HostStatus::ModuleFailed => palette.danger,
                HostStatus::Unsupported => palette.warn,
                _ => palette.text_muted,
            };
            return (status.label(lang).to_string(), color);
        }
        let ime = if self.state.ime_composing {
            lang.pick(" · IME composing", " · 输入法组合中")
        } else {
            ""
        };
        let focus = match self.state.text_focus {
            Some("search") => lang.pick(" · searching", " · 搜索中").to_string(),
            Some(id) => format!(" · {} {id}", lang.pick("editing", "正在编辑")),
            None => String::new(),
        };
        let status = match lang {
            crate::settings::Lang::En => {
                format!("Saved · revision {}{ime}{focus}", self.saved_revision)
            }
            crate::settings::Lang::Zh => {
                format!("已保存 · 修订 {}{ime}{focus}", self.saved_revision)
            }
        };
        (status, palette.text_muted)
    }
}

impl eframe::App for App {
    fn update(&mut self, ctx: &egui::Context, _frame: &mut eframe::Frame) {
        self.poll_bridge();
        self.handle_overlay(ctx);
        self.handle_input(ctx);
        let palette = crate::theme::palette(self.state.shell);
        palette.apply(ctx);

        let (status, color) = self.status_text();
        self.state.status = status;
        self.state.status_color = color;

        egui::CentralPanel::default()
            .frame(
                egui::Frame::new()
                    .fill(if self.state.transparent {
                        egui::Color32::TRANSPARENT
                    } else {
                        palette.base
                    })
                    .inner_margin(egui::Margin::same(0)),
            )
            .show(ctx, |ui| {
                menu::draw(ui, &mut self.store, &mut self.state);
            });

        if self.state.reset_requested {
            self.state.reset_requested = false;
            self.state.texts.clear();
            self.state.recording = None;
            self.state.color_open = None;
            self.state.slider_drag = None;
            match self.store.reset() {
                Ok(()) => {}
                Err(error) => self.store.set_error("resetButton", Some(error)),
            }
        }
        if std::env::var_os("NOCTURNE_GUI_TRACE").is_some() {
            let ime = ctx.output(|output| output.ime.is_some());
            egui::Area::new(egui::Id::new("ime_debug"))
                .anchor(egui::Align2::LEFT_BOTTOM, egui::vec2(8.0, -32.0))
                .show(ctx, |ui| {
                    ui.label(
                        egui::RichText::new(format!(
                            "ime_output={ime} focused={} events={} text_focus={:?}",
                            ctx.input(|input| input.focused),
                            ctx.input(|input| input.events.len()),
                            self.state.text_focus
                        ))
                        .size(9.0)
                        .color(palette.warn),
                    );
                });
        }
        if self.store.revision() != self.saved_revision {
            self.save();
        }
        if self.state.ui_dirty {
            let layout = UiLayout {
                shell: match self.state.shell {
                    Shell::Fatality => "Fatality".into(),
                    Shell::Dropdown => "Dropdown".into(),
                },
                category: self.state.category,
                order: self.state.panel_order.clone(),
                panels: self.state.panels.clone(),
            };
            if let Err(error) = self.ui_store.save(&layout) {
                self.save_error = Some(format!("Save UI failed: {error}"));
            }
            self.state.ui_dirty = false;
        }
        if self.state.recording.is_some()
            || self.state.text_focus.is_some()
            || self.state.ime_composing
        {
            ctx.request_repaint();
        }
        if self.bridge.is_some() || self.overlay {
            ctx.request_repaint_after(Duration::from_millis(100));
        }
    }
}

fn install_fonts(ctx: &egui::Context) -> Result<(), String> {
    let path = "/usr/share/fonts/noto-cjk/NotoSansCJK-Regular.ttc";
    let bytes = std::fs::read(path).map_err(|error| format!("{path}: {error}"))?;
    let mut fonts = egui::FontDefinitions::default();
    fonts.font_data.insert(
        "noto-cjk".to_owned(),
        Arc::new(egui::FontData::from_owned(bytes)),
    );
    let bold_path = "/usr/share/fonts/noto-cjk/NotoSansCJK-Bold.ttc";
    let bold = std::fs::read(bold_path).map_err(|error| format!("{bold_path}: {error}"))?;
    fonts.font_data.insert(
        "noto-cjk-bold".to_owned(),
        Arc::new(egui::FontData::from_owned(bold)),
    );
    for family in [egui::FontFamily::Proportional, egui::FontFamily::Monospace] {
        fonts
            .families
            .entry(family)
            .or_default()
            .insert(0, "noto-cjk".to_owned());
    }
    fonts.families.insert(
        egui::FontFamily::Name("bold".into()),
        vec!["noto-cjk-bold".to_owned(), "noto-cjk".to_owned()],
    );
    ctx.set_fonts(fonts);
    Ok(())
}

pub fn run(overlay: bool) -> eframe::Result {
    let options = eframe::NativeOptions {
        viewport: {
            let mut viewport = egui::ViewportBuilder::default()
                .with_title("Nocturne · Controls")
                .with_inner_size(if overlay {
                    [960.0, 600.0]
                } else {
                    [1000.0, 720.0]
                })
                .with_min_inner_size([720.0, 480.0]);
            if overlay {
                viewport = viewport
                    .with_decorations(false)
                    .with_transparent(true)
                    .with_always_on_top()
                    .with_visible(std::env::var_os("NOCTURNE_STATE").is_none());
            }
            viewport
        },
        renderer: eframe::Renderer::Wgpu,
        ..Default::default()
    };
    let dir = std::env::var_os("NOCTURNE_GUI_STATE")
        .map(PathBuf::from)
        .unwrap_or_else(|| PathBuf::from("state"));
    let config = ConfigFile::new(&dir);
    let ui_store = UiStore::new(&dir);
    eframe::run_native(
        "Nocturne · Controls",
        options,
        Box::new(move |cc| {
            if let Err(error) = install_fonts(&cc.egui_ctx) {
                eprintln!("font: {error}");
            }
            Ok(Box::new(App::new(config, ui_store, overlay)))
        }),
    )
}
