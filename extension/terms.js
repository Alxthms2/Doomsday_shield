// Doomsday Shield – keyword engine (shared by content script and popup)
// Three strength levels:
//   light    → only blocks when the movie is mentioned AND a spoiler-ish word appears
//   balanced → blocks any clear mention of the movie (default)
//   strict   → also blocks cast / character names and the bare word "doomsday"

(function (root) {
  // Phrases that almost certainly mean the movie
  const MOVIE = [
    "avengers doomsday", "avengers: doomsday", "avengers - doomsday", "avengers–doomsday",
    "#avengersdoomsday", "#doomsday", "avengersdoomsday", "avengers 5", "avengers v",
    "doctor doom", "dr doom", "dr. doom", "victor von doom", "von doom", "rdj doom",
    "doomsday spoiler", "doomsday spoilers", "doomsday leak", "doomsday leaks",
    "doomsday ending", "doomsday post credit", "doomsday post-credit", "doomsday cameo",
    "doomsday review", "doomsday reaction", "doomsday trailer", "doomsday box office"
  ];

  // Words that turn a bare "doomsday" into the movie
  const CONTEXT = [
    "marvel", "mcu", "avengers", "russo", "russos", "rdj", "downey", "secret wars",
    "fantastic four", "x-men", "xmen", "thor", "loki", "wakanda", "thunderbolts",
    "multiverse", "kevin feige", "feige", "disney"
  ];

  // Spoiler-ish signals (used by "light" mode)
  const SPOILER = [
    "spoiler", "spoilers", "leak", "leaked", "leaks", "ending", "ends with", "dies", "died",
    "death", "killed", "kills", "cameo", "cameos", "post-credit", "post credit",
    "mid-credit", "mid credit", "end credit", "twist", "reveal", "revealed", "returns",
    "plot", "final battle", "funeral", "sacrifice", "who dies", "scene", "surprise"
  ];

  // Cast + characters (strict mode only — high false-positive risk)
  const PEOPLE = [
    "robert downey jr", "downey jr", "chris hemsworth", "tom hiddleston", "anthony mackie",
    "sebastian stan", "letitia wright", "paul rudd", "florence pugh", "pedro pascal",
    "vanessa kirby", "joseph quinn", "ebon moss-bachrach", "simu liu", "winston duke",
    "tenoch huerta", "wyatt russell", "david harbour", "hannah john-kamen", "lewis pullman",
    "danny ramirez", "patrick stewart", "ian mckellen", "alan cumming", "rebecca romijn",
    "james marsden", "kelsey grammer", "channing tatum", "chris evans",
    "steve rogers", "sam wilson", "bucky barnes", "shuri", "ant-man", "scott lang",
    "yelena", "red guardian", "us agent", "u.s. agent", "sentry", "namor", "m'baku",
    "shang-chi", "reed richards", "sue storm", "johnny storm", "ben grimm", "the thing",
    "human torch", "invisible woman", "mister fantastic", "professor x", "charles xavier",
    "magneto", "nightcrawler", "mystique", "cyclops", "gambit", "beast", "latveria",
    "thor", "loki", "fantastic four", "x-men", "thunderbolts", "avengers", "new avengers", "scarlet witch", "wanda", "spider-man", "deadpool", "wolverine"
  ];

  function esc(s) { return s.replace(/[.*+?^${}()|[\]\\]/g, "\\$&"); }

  // Word-boundary-ish regex that also works with #, :, - and apostrophes
  function makeRegex(list) {
    const parts = list
      .map((t) => t.trim().toLowerCase())
      .filter(Boolean)
      .sort((a, b) => b.length - a.length)
      .map((t) => esc(t).replace(/\s+/g, "[\\s\\-_:]*"));
    if (!parts.length) return null;
    return new RegExp("(?:^|[^a-z0-9])(" + parts.join("|") + ")(?=$|[^a-z0-9])", "i");
  }

  const RX = {
    movie: makeRegex(MOVIE),
    context: makeRegex(CONTEXT),
    spoiler: makeRegex(SPOILER),
    people: makeRegex(PEOPLE),
    bare: /(?:^|[^a-z0-9])(doomsday)(?=$|[^a-z0-9])/i
  };

  /**
   * Decide whether a chunk of text is a Doomsday spoiler risk.
   * @returns {string|null} the matched term (for the overlay label) or null.
   */
  function classify(text, level, customRx) {
    if (!text || text.length < 4) return null;
    const t = text.toLowerCase();

    if (customRx) {
      const c = t.match(customRx);
      if (c) return c[1];
    }

    const movie = t.match(RX.movie);
    let movieHit = movie ? movie[1] : null;
    if (!movieHit) {
      const bare = t.match(RX.bare);
      if (bare && (level === "strict" || RX.context.test(t))) movieHit = bare[1];
    }

    if (level === "light") {
      if (!movieHit) return null;
      const sp = t.match(RX.spoiler);
      return sp ? movieHit : null;
    }

    if (movieHit) return movieHit;

    if (level === "strict") {
      const p = t.match(RX.people);
      if (p) return p[1];
    }
    return null;
  }

  root.DoomsdayTerms = { classify, makeRegex, lists: { MOVIE, CONTEXT, SPOILER, PEOPLE } };
})(typeof window !== "undefined" ? window : self);
