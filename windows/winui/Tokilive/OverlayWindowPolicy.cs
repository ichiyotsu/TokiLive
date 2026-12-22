namespace Tokilive;

internal sealed record OverlayStats(long? Likes = null, long? Danmaku = null, long? Online = null, string Watched = "")
{
    public OverlayStats AddDanmaku() => this with { Danmaku = Danmaku == long.MaxValue ? long.MaxValue : (Danmaku ?? 0) + 1 };
    public static string Format(long? count) => count switch
    {
        null => "—",
        >= 100_000 => (count.Value / 10_000d).ToString("0.#", System.Globalization.CultureInfo.InvariantCulture) + "万",
        _ => count.Value.ToString(System.Globalization.CultureInfo.InvariantCulture)
    };
    public (string Caption, string Value) Audience => Online is not null || string.IsNullOrWhiteSpace(Watched)
        ? ("在线", Format(Online))
        : ("看过", Watched.Replace("人看过", "").Trim());
}

internal static class OverlayWindowPolicy
{
    public static bool Expired(DateTimeOffset timestamp, DateTimeOffset now, double lifetimeSeconds) =>
        (now - timestamp).TotalSeconds > lifetimeSeconds;

    public static List<T> Active<T>(IEnumerable<T> source, DateTimeOffset now,
        Func<T, DateTimeOffset> time, Func<T, double> lifetime, int cap) =>
        source.Where(item => !Expired(time(item), now, lifetime(item))).TakeLast(Math.Max(1, cap)).ToList();

    public static (int Width, int Height) LivePreset(string layout, bool pills) =>
        layout == "v" ? (150, pills ? 340 : 120) : (460, pills ? 280 : 60);

    public static bool Vertical(string layout, int width, int height) =>
        layout == "v" || (layout == "auto" && height > 0 && width / (double)height <= 1.8);
}
