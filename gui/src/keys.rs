use x11rb::{
    connection::Connection, protocol::xproto::ConnectionExt, rust_connection::RustConnection,
};

const RIGHT_SHIFT: u8 = 62;

pub struct KeyState {
    connection: RustConnection,
    keycode: u8,
    token: String,
}

fn keysym(token: &str) -> Option<u32> {
    let mut chars = token.chars();
    if let (Some(ch), None) = (chars.next(), chars.next())
        && ch.is_ascii_alphanumeric()
    {
        return Some(ch as u32);
    }
    match token {
        "Space" => Some(0x20),
        "Enter" => Some(0xff0d),
        "Escape" => Some(0xff1b),
        "Tab" => Some(0xff09),
        "Backspace" => Some(0xff08),
        "Delete" => Some(0xffff),
        "Insert" => Some(0xff63),
        "Home" => Some(0xff50),
        "End" => Some(0xff57),
        "PageUp" => Some(0xff55),
        "PageDown" => Some(0xff56),
        "ArrowLeft" => Some(0xff51),
        "ArrowUp" => Some(0xff52),
        "ArrowRight" => Some(0xff53),
        "ArrowDown" => Some(0xff54),
        value if value.starts_with('F') => {
            let number: u32 = value[1..].parse().ok()?;
            (1..=12).contains(&number).then_some(0xffbe + number - 1)
        }
        _ => None,
    }
}

impl KeyState {
    pub fn new() -> Option<Self> {
        let (connection, _) = x11rb::connect(None).ok()?;
        Some(Self {
            connection,
            keycode: RIGHT_SHIFT,
            token: "RSHIFT".into(),
        })
    }

    pub fn set_key(&mut self, token: &str) {
        if self.token == token {
            return;
        }
        if token == "RSHIFT" {
            self.token = token.into();
            self.keycode = RIGHT_SHIFT;
            return;
        }
        let Some(wanted) = keysym(token) else {
            return;
        };
        let setup = self.connection.setup();
        let min = setup.min_keycode;
        let count = setup.max_keycode.saturating_sub(min).saturating_add(1);
        let Ok(cookie) = self.connection.get_keyboard_mapping(min, count) else {
            return;
        };
        let Ok(reply) = cookie.reply() else {
            return;
        };
        let per = reply.keysyms_per_keycode.max(1) as usize;
        if let Some(index) = reply
            .keysyms
            .chunks(per)
            .position(|chunk| chunk.contains(&wanted))
        {
            self.keycode = min + index as u8;
            self.token = token.into();
        }
    }

    pub fn debug(&self) -> (String, u8) {
        (self.token.clone(), self.keycode)
    }

    pub fn pressed(&self) -> bool {
        let Ok(cookie) = self.connection.query_keymap() else {
            return false;
        };
        let Ok(reply) = cookie.reply() else {
            return false;
        };
        let index = (self.keycode / 8) as usize;
        let bit = 1u8 << (self.keycode % 8);
        reply.keys.get(index).is_some_and(|byte| byte & bit != 0)
    }
}
