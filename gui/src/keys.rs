use x11rb::{
    connection::Connection, protocol::xproto::ConnectionExt, rust_connection::RustConnection,
};

const RIGHT_SHIFT: u8 = 62;

pub struct KeyState {
    connection: RustConnection,
}

impl KeyState {
    pub fn new() -> Option<Self> {
        let (connection, _) = x11rb::connect(None).ok()?;
        Some(Self { connection })
    }

    pub fn right_shift(&self) -> bool {
        let Ok(cookie) = self.connection.query_keymap() else {
            return false;
        };
        let Ok(reply) = cookie.reply() else {
            return false;
        };
        let index = (RIGHT_SHIFT / 8) as usize;
        let bit = 1u8 << (RIGHT_SHIFT % 8);
        reply.keys.get(index).is_some_and(|byte| byte & bit != 0)
    }
}
