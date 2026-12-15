use egui::{Color32, CornerRadius, FontId, TextStyle};

#[derive(Clone, Copy, PartialEq, Eq, Debug)]
pub enum Shell {
    Fatality,
    Dropdown,
}

impl Shell {
    pub fn title(self) -> &'static str {
        match self {
            Self::Fatality => "Fatality",
            Self::Dropdown => "DarkClient",
        }
    }

    pub fn other(self) -> Self {
        match self {
            Self::Fatality => Self::Dropdown,
            Self::Dropdown => Self::Fatality,
        }
    }
}

#[derive(Clone, Copy, Debug)]
pub struct Palette {
    pub base: Color32,
    pub surface: Color32,
    pub surface_hover: Color32,
    pub elevated: Color32,
    pub border: Color32,
    pub text: Color32,
    pub text_dim: Color32,
    pub text_muted: Color32,
    pub accent: Color32,
    pub accent_dim: Color32,
    pub danger: Color32,
    pub warn: Color32,
    pub radius: CornerRadius,
    pub inner: CornerRadius,
}

pub fn palette(shell: Shell) -> Palette {
    match shell {
        Shell::Fatality => Palette {
            base: Color32::from_rgb(0x15, 0x15, 0x15),
            surface: Color32::from_rgb(0x1C, 0x1C, 0x1C),
            surface_hover: Color32::from_rgb(0x24, 0x24, 0x24),
            elevated: Color32::from_rgb(0x20, 0x20, 0x20),
            border: Color32::from_rgb(0x2C, 0x2C, 0x2C),
            text: Color32::from_rgb(0xF0, 0xF0, 0xF0),
            text_dim: Color32::from_rgb(0xA7, 0xA7, 0xA7),
            text_muted: Color32::from_rgb(0x6C, 0x6C, 0x6C),
            accent: Color32::from_rgb(0xFF, 0x61, 0x5A),
            accent_dim: Color32::from_rgb(0xB0, 0x3A, 0x38),
            danger: Color32::from_rgb(0xE2, 0x4A, 0x4A),
            warn: Color32::from_rgb(0xF0, 0xAA, 0x3C),
            radius: CornerRadius::same(7),
            inner: CornerRadius::same(4),
        },
        Shell::Dropdown => Palette {
            base: Color32::from_rgb(0x0C, 0x0D, 0x10),
            surface: Color32::from_rgb(0x11, 0x12, 0x16),
            surface_hover: Color32::from_rgb(0x17, 0x19, 0x20),
            elevated: Color32::from_rgb(0x18, 0x1B, 0x21),
            border: Color32::from_rgb(0x24, 0x27, 0x31),
            text: Color32::from_rgb(0xE8, 0xEA, 0xF0),
            text_dim: Color32::from_rgb(0x9A, 0x9D, 0xA8),
            text_muted: Color32::from_rgb(0x5E, 0x62, 0x6E),
            accent: Color32::from_rgb(0x26, 0xC6, 0x9C),
            accent_dim: Color32::from_rgb(0x1A, 0x7A, 0x64),
            danger: Color32::from_rgb(0xE2, 0x4A, 0x4A),
            warn: Color32::from_rgb(0xF0, 0xAA, 0x3C),
            radius: CornerRadius::same(7),
            inner: CornerRadius::same(4),
        },
    }
}

impl Palette {
    pub fn apply(&self, ctx: &egui::Context) {
        let mut visuals = egui::Visuals::dark();
        visuals.panel_fill = self.base;
        visuals.window_fill = self.base;
        visuals.extreme_bg_color = self.elevated;
        visuals.faint_bg_color = self.surface;
        visuals.window_stroke = egui::Stroke::new(1.0_f32, self.border);
        visuals.window_corner_radius = CornerRadius::same(4);
        visuals.menu_corner_radius = CornerRadius::same(4);
        visuals.override_text_color = Some(self.text);
        visuals.selection.bg_fill = self.accent.gamma_multiply(0.28);
        visuals.selection.stroke = egui::Stroke::new(1.0_f32, self.accent);
        visuals.widgets.noninteractive.bg_fill = self.base;
        visuals.widgets.noninteractive.bg_stroke = egui::Stroke::new(1.0_f32, self.border);
        visuals.widgets.noninteractive.fg_stroke = egui::Stroke::new(1.0_f32, self.text_dim);
        visuals.widgets.inactive.bg_fill = self.elevated;
        visuals.widgets.inactive.weak_bg_fill = self.elevated;
        visuals.widgets.inactive.bg_stroke = egui::Stroke::new(1.0_f32, self.border);
        visuals.widgets.inactive.fg_stroke = egui::Stroke::new(1.0_f32, self.text_dim);
        visuals.widgets.hovered.bg_fill = self.surface_hover;
        visuals.widgets.hovered.weak_bg_fill = self.surface_hover;
        visuals.widgets.hovered.bg_stroke = egui::Stroke::new(1.0_f32, self.border);
        visuals.widgets.hovered.fg_stroke = egui::Stroke::new(1.0_f32, self.text);
        visuals.widgets.active.bg_fill = self.elevated;
        visuals.widgets.active.bg_stroke = egui::Stroke::new(1.0_f32, self.accent_dim);
        visuals.widgets.active.fg_stroke = egui::Stroke::new(1.0_f32, self.accent);
        ctx.set_visuals(visuals);
        ctx.all_styles_mut(|style| {
            style.spacing.item_spacing = egui::vec2(6.0, 3.0);
            style.spacing.button_padding = egui::vec2(6.0, 2.0);
            style.spacing.interact_size = egui::vec2(24.0, 20.0);
            style.spacing.slider_width = 90.0;
            style.spacing.combo_width = 96.0;
            style.spacing.scroll.bar_width = 4.0;
            style
                .text_styles
                .insert(TextStyle::Body, FontId::proportional(12.0));
            style
                .text_styles
                .insert(TextStyle::Button, FontId::proportional(11.0));
            style
                .text_styles
                .insert(TextStyle::Small, FontId::proportional(9.5));
            style
                .text_styles
                .insert(TextStyle::Heading, FontId::proportional(16.0));
            style
                .text_styles
                .insert(TextStyle::Monospace, FontId::monospace(11.0));
        });
    }
}
