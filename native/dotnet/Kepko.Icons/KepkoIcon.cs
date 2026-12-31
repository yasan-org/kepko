using System;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;

namespace Glass.Yasan.Kepko.Icons;

/// <summary>
/// Renders a Kepko icon as a resolution-independent vector tinted with the control's foreground.
/// </summary>
public sealed class KepkoIcon : Control
{
    public const double DefaultSize = 16d;

    public static readonly DependencyProperty IconProperty =
        DependencyProperty.Register(
            nameof(Icon),
            typeof(string),
            typeof(KepkoIcon),
            new FrameworkPropertyMetadata(null, FrameworkPropertyMetadataOptions.AffectsRender));

    public KepkoIcon()
    {
        Focusable = false;
        IsTabStop = false;
    }

    public string? Icon
    {
        get => (string?)GetValue(IconProperty);
        set => SetValue(IconProperty, value);
    }

    protected override void OnPropertyChanged(DependencyPropertyChangedEventArgs e)
    {
        base.OnPropertyChanged(e);
        if (e.Property == ForegroundProperty)
        {
            InvalidateVisual();
        }
    }

    protected override Size MeasureOverride(Size availableSize)
    {
        var width = double.IsInfinity(availableSize.Width)
            ? DefaultSize
            : Math.Min(DefaultSize, availableSize.Width);
        var height = double.IsInfinity(availableSize.Height)
            ? DefaultSize
            : Math.Min(DefaultSize, availableSize.Height);
        return new Size(width, height);
    }

    protected override void OnRender(DrawingContext drawingContext)
    {
        if (string.IsNullOrEmpty(Icon) || !KepkoIcons.TryGet(Icon, out var geometry) || geometry is null)
        {
            return;
        }

        var size = Math.Min(ActualWidth, ActualHeight);
        if (size <= 0d)
        {
            return;
        }

        var scale = size / KepkoIcons.ViewportSize;
        var offsetX = (ActualWidth - size) / 2d;
        var offsetY = (ActualHeight - size) / 2d;
        drawingContext.PushTransform(new TranslateTransform(offsetX, offsetY));
        drawingContext.PushTransform(new ScaleTransform(scale, scale));
        drawingContext.DrawGeometry(Foreground, null, geometry);
        drawingContext.Pop();
        drawingContext.Pop();
    }
}
