# Glass.Yasan.Kepko.Icons

Kepko icons as frozen, tintable WPF vector geometries generated from Kepko's `icons.yaml` manifest.

## Usage

Use the `KepkoIcon` control, which renders an icon in the control's `Foreground` color and keeps
the icon's 24x24 viewport and padding intact:

```xml
<Window ...
        xmlns:kepko="clr-namespace:Glass.Yasan.Kepko.Icons;assembly=Glass.Yasan.Kepko.Icons">
    <kepko:KepkoIcon Icon="home" Width="16" Height="16" Foreground="{DynamicResource TextBrush}" />
</Window>
```

Or use a geometry directly with a `Path` inside a fixed 24x24 `Canvas` in a `Viewbox`:

```xml
<Viewbox Width="16" Height="16">
    <Canvas Width="24" Height="24">
        <Path Data="{x:Static kepko:KepkoIcons.Home}" Fill="Black" />
    </Canvas>
</Viewbox>
```

Geometry properties and `KepkoIcons.Get("home")` are available for every icon id, and
`KepkoIcon.Icon` accepts the same stable string ids. All geometries are frozen and normalized to
a 24x24 viewport.
