Cases for rules the plugin and the web map each implement. Every file is read by the tests of each side
that has the rule, so changing a rule means changing its cases here and every implementation until all pass.

| File                  | Plugin                          | Web map            |
|-----------------------|---------------------------------|--------------------|
| `icon-tint.json`      | `MarkerIconsImpl.monochrome`    | `pixels.js`        |
| `layer-scales.json`   | `LayerScale`                    | `settingvalues.js` |
| `world-limits.json`   | `ConfigEditor.normalizeLimit`   | `settingvalues.js` |
| `region-colors.json`  |                                 | `regioncolors.js`  |
| `settings-rebase.json`|                                 | `settingvalues.js` |

Pixels are ARGB hex, as Java reads them.
