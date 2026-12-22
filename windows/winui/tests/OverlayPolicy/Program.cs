using Tokilive;

static void Check(bool condition, string test)
{
    if (!condition) throw new Exception(test);
    Console.WriteLine("PASS " + test);
}

var now = DateTimeOffset.UnixEpoch + TimeSpan.FromHours(1);
var lines = new[]
{
    (Name: "expired", At: now.AddSeconds(-31), Life: 30d),
    (Name: "long-superchat", At: now.AddSeconds(-31), Life: 60d),
    (Name: "fresh", At: now.AddSeconds(-1), Life: 30d),
    (Name: "persistent", At: now.AddSeconds(-500), Life: double.PositiveInfinity)
};
var active = OverlayWindowPolicy.Active(lines, now, x => x.At, x => x.Life, 3);
Check(active.Select(x => x.Name).SequenceEqual(new[] { "long-superchat", "fresh", "persistent" }), "expired lines are omitted; Super Chat duration and infinite mode remain");
Check(OverlayWindowPolicy.Active(lines, now, x => x.At, x => x.Life, 1).Single().Name == "persistent", "newest cap preserves event order, not wall-clock order");
Check(!OverlayWindowPolicy.Expired(now.AddSeconds(-6), now, 6), "interaction stays through six seconds");
Check(OverlayWindowPolicy.Expired(now.AddSeconds(-7), now, 6), "interaction expires after six seconds");
Check(!OverlayWindowPolicy.Vertical("auto", 460, 64) && OverlayWindowPolicy.Vertical("auto", 210, 160), "auto orientation follows actual viewport");
Check(OverlayWindowPolicy.Vertical("v", 460, 64), "explicit orientation wins over ratio");
Check(OverlayWindowPolicy.LivePreset("h", false) == (460, 60), "original compact horizontal window");
Check(OverlayWindowPolicy.LivePreset("v", true) == (150, 340), "original vertical window gains room for interactions");
var blank = new OverlayStats();
Check(OverlayStats.Format(blank.Likes) == "—", "missing metric does not masquerade as zero");
Check(blank.AddDanmaku().AddDanmaku().Danmaku == 2, "stats count each real event independently of filtering");
Check((blank with { Watched = "1.2万人看过" }).Audience == ("看过", "1.2万"), "watched fallback correctly labeled");
Check((blank with { Watched = "1.2万人看过", Online = 0 }).Audience == ("在线", "0"), "real zero online is not replaced by watched");
