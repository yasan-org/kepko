using System.Collections.Generic;
using System.Linq;
using System.Reflection;
using System.Threading;
using System.Windows;
using System.Windows.Media;
using System.Windows.Media.Imaging;
using Glass.Yasan.Kepko.Icons;
using Xunit;

namespace Glass.Yasan.Kepko.Icons.Tests;

public sealed class KepkoIconsTests
{
    [Fact]
    public void ExposesEveryGeometryAsAProperty()
    {
        var properties = typeof(KepkoIcons)
            .GetProperties(BindingFlags.Public | BindingFlags.Static)
            .Where(property => property.PropertyType == typeof(Geometry))
            .ToArray();

        Assert.Equal(KepkoIcons.All.Count, properties.Length);
        Assert.Equal(
            KepkoIcons.All.Count,
            properties.Select(property => (Geometry?)property.GetValue(null)).Distinct().Count());
        Assert.True(KepkoIcons.All.ContainsKey("home"));
    }

    [Fact]
    public void LooksUpIconsById()
    {
        Assert.Same(KepkoIcons.Home, KepkoIcons.Get("home"));
        Assert.True(KepkoIcons.TryGet("home", out var geometry));
        Assert.Same(KepkoIcons.Home, geometry);
        Assert.False(KepkoIcons.TryGet("not_an_icon", out _));
        Assert.Throws<KeyNotFoundException>(() => KepkoIcons.Get("not_an_icon"));
    }

    [Fact]
    public void GeometriesAreFrozenAndNonEmpty()
    {
        foreach (var (id, geometry) in KepkoIcons.All)
        {
            Assert.True(geometry.IsFrozen, $"{id} is not frozen");
            Assert.False(geometry.IsEmpty(), $"{id} is empty");
            Assert.True(geometry.Bounds.Width > 0d, $"{id} has no width");
            Assert.True(geometry.Bounds.Height > 0d, $"{id} has no height");
        }
    }

    [Fact]
    public void GeometriesFitTheNormalizedViewport()
    {
        const double tolerance = 1d;
        foreach (var (id, geometry) in KepkoIcons.All)
        {
            var bounds = geometry.Bounds;
            Assert.InRange(bounds.Left, -tolerance, KepkoIcons.ViewportSize + tolerance);
            Assert.InRange(bounds.Top, -tolerance, KepkoIcons.ViewportSize + tolerance);
            Assert.InRange(bounds.Right, -tolerance, KepkoIcons.ViewportSize + tolerance);
            Assert.InRange(bounds.Bottom, -tolerance, KepkoIcons.ViewportSize + tolerance);
            Assert.True(bounds.Width <= KepkoIcons.ViewportSize + 2 * tolerance, $"{id} is wider than the viewport");
            Assert.True(bounds.Height <= KepkoIcons.ViewportSize + 2 * tolerance, $"{id} is taller than the viewport");
        }
    }

    [Fact]
    public void PreservesNonzeroFillRuleThroughViewportTransform()
    {
        Assert.True(KepkoIcons.ExtensionOff.FillContains(new Point(6.33d, 8.26d)));
    }

    [Fact]
    public void RendersWithKepkoIconControl()
    {
        Exception? failure = null;
        var thread = new Thread(() =>
        {
            try
            {
                var control = new KepkoIcon { Icon = "home", Width = 16d, Height = 16d };
                control.Measure(new Size(16d, 16d));
                control.Arrange(new Rect(0d, 0d, 16d, 16d));
                var bitmap = new RenderTargetBitmap(16, 16, 96d, 96d, PixelFormats.Pbgra32);
                bitmap.Render(control);
            }
            catch (Exception exception)
            {
                failure = exception;
            }
        });
        thread.SetApartmentState(ApartmentState.STA);
        thread.Start();
        thread.Join();
        Assert.Null(failure);
    }
}
