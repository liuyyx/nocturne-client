use crate::settings::Chord;
use x11rb::{
    connection::Connection, protocol::xproto::ConnectionExt, rust_connection::RustConnection,
};

const RIGHT_SHIFT: u8 = 62;
const CONTROL_L: u32 = 0xffe3;
const SHIFT_L: u32 = 0xffe1;
const ALT_L: u32 = 0xffe9;

pub struct KeyState {
    connection: RustConnection,
    keycode: u8,
    modifier_keycodes: Vec<u8>,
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

fn key_down(keys: &[u8], keycode: u8) -> bool {
    let index = (keycode / 8) as usize;
    let bit = 1u8 << (keycode % 8);
    keys.get(index).is_some_and(|byte| byte & bit != 0)
}

impl KeyState {
    pub fn new() -> Option<Self> {
        let (connection, _) = x11rb::connect(None).ok()?;
        Some(Self {
            connection,
            keycode: RIGHT_SHIFT,
            modifier_keycodes: Vec::new(),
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
            self.modifier_keycodes.clear();
            return;
        }
        let Ok(chord) = Chord::parse(token) else {
            return;
        };
        let Some(main_sym) = keysym(&chord.key) else {
            return;
        };
        let mut wanted = vec![main_sym];
        if chord.ctrl {
            wanted.push(CONTROL_L);
        }
        if chord.shift {
            wanted.push(SHIFT_L);
        }
        if chord.alt {
            wanted.push(ALT_L);
        }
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
        let mut codes = Vec::with_capacity(wanted.len());
        for sym in wanted {
            let Some(index) = reply
                .keysyms
                .chunks(per)
                .position(|chunk| chunk.contains(&sym))
            else {
                return;
            };
            codes.push(min + index as u8);
        }
        self.keycode = codes[0];
        self.modifier_keycodes = codes[1..].to_vec();
        self.token = chord.name();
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
        key_down(&reply.keys, self.keycode)
            && self
                .modifier_keycodes
                .iter()
                .all(|&code| key_down(&reply.keys, code))
    }
}
