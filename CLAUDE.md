# PcWidgets: notes for agents

- Never run `m`/`lunch`/soong here to test; the code compiles for the first time in the full build, so read it twice.
- Widgets are RemoteViews (no Glance): layouts in `res/layout/widget_*.xml`, two sizes per widget (`SizeF` map).
- Network only after the person picks a place (`WeatherSetupActivity`); no API keys, Open-Meteo only.
- UI text: pt-BR in `res/values-pt`, English in `res/values`; what happened and what to do, no em dash.
- Names start with an English verb or prefix. Tables over if/else (`WeatherCondition.BY_CODE`, `NAMED_DAYS`).
- Commits: no AI attribution lines.
