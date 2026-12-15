mod anim;
mod app;
mod config;
mod import;
mod layout;
mod menu;
mod settings;
mod theme;
mod widgets;

fn main() {
    let args: Vec<String> = std::env::args().skip(1).collect();
    if let Some(index) = args.iter().position(|arg| arg == "--import-v1") {
        let Some(path) = args.get(index + 1) else {
            eprintln!("usage: nocturne-gui --import-v1 <modules.json> [--apply]");
            std::process::exit(2);
        };
        let apply = args.iter().any(|arg| arg == "--apply");
        let directory = std::env::var_os("NOCTURNE_GUI_STATE")
            .map(std::path::PathBuf::from)
            .unwrap_or_else(|| std::path::PathBuf::from("state"));
        let action = if apply {
            import::Action::Apply
        } else {
            import::Action::Preview
        };
        if let Err(error) = import::run(std::path::Path::new(path), &directory, action) {
            eprintln!("error: {error}");
            std::process::exit(1);
        }
        return;
    }
    if let Err(error) = app::run() {
        eprintln!("Nocturne: {error:?}");
        std::process::exit(1);
    }
}
