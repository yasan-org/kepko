# kepko-icons

Kepko icons as static SVG markup embedded in the crate, generated from Kepko's `icons.yaml` manifest.

## Usage

Add the crate to your `Cargo.toml`:

```toml
[dependencies]
kepko-icons = "1"
```

Look up an icon by its stable id (the `icons.yaml` name without the `ic_` prefix), request its SVG
markup, or iterate over every icon:

```rust
use kepko_icons::{icon, svg, ICONS};

let add = icon("add").expect("icon exists");
assert!(add.template);
println!("{}", add.svg);

let markup = svg("home");
for icon in ICONS {
    println!("{}", icon.name);
}
```

`ICONS` is sorted by name. An icon's `template` flag is `true` when it should be rendered as a
tintable template. All SVGs use a 24x24 viewport except `brand_google_maps`, which uses
17x24.362572.
