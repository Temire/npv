# PAR-3 — WCAG AA button/label contrast (npv-web, npv-web-admin)

Status: done. Code in `0830bab` (origin/dev). Live: `npv-web:0830bab` and `npv-web-admin:0830bab` (2026-12-10). Admin rollback: `NPV_RELEASE=4f672d0 deployment/application/deploy.sh --no-deps npv-web-admin`.
Method: WCAG 2.x relative luminance; translucent colours alpha-blended over their real background.
Thresholds: 4.5:1 for normal text and 3:1 for large text. Every pair below is held to 4.5:1. Checker: `/tmp/par3/contrast.py` (temporary).
Before the fix: 19 of the checked pairs failed, including MUI disabled `rgba(0,0,0,.26)` on `rgba(0,0,0,.12)` = 1.85:1, NpvButton disabled `#C4C4C4` = 1.81:1, and error `#b7654d` with white = 4.22:1.
After the fix: all 63 pairs pass.

Token sources: `frontend/*/src/themes/themes.ts` (palette, contrastThreshold 4.5, action.disabled*), `src/components/button/button.tsx` (NpvButton variants and disabled), `src/template.css` / `index.css` (CSS vars, .btn variants), `tailwind.config.js` (npv_disabled*, admin npv_danger/npv_success).

```
PASS 10.44 (need 4.5) web contained primary: #fff on #720b73
PASS 14.20 (need 4.5) web contained primary:hover (dark): #fff on rgb(79,7,80)
PASS  6.62 (need 4.5) web NpvButton Primary:hover (primary.light): #fff on rgb(142,59,143)
PASS  8.49 (need 4.5) web NpvButton Secondary:hover (secondary.light): #fff on rgb(76,76,85)
PASS 10.44 (need 4.5) web NpvButton outline hover (primary): #fff on #720b73
PASS 16.12 (need 4.5) web NpvButton SecondaryOutline idle: #20202b on #fff
PASS 16.12 (need 4.5) web NpvButton SecondaryOutline hover: #fff on #20202b
PASS 10.44 (need 4.5) web text/outlined primary on paper: #720b73 on #fff
PASS  9.69 (need 4.5) web text/outlined primary on canvas: #720b73 on #f7f6f8
PASS  9.70 (need 4.5) web outlined primary:hover 4% tint: #720b73 on rgba(114,11,115,0.04)
PASS  5.78 (need 4.5) web contained error: #fff on #9e4f3b
PASS  5.78 (need 4.5) web text error on paper: #9e4f3b on #fff
PASS  5.36 (need 4.5) web text error on canvas: #9e4f3b on #f7f6f8
PASS  9.37 (need 4.5) web contained error:hover (dark): #fff on rgb(110,55,41)
PASS  5.99 (need 4.5) web contained warning: #fff on #8f560f
PASS  5.99 (need 4.5) web text warning on paper: #8f560f on #fff
PASS  5.71 (need 4.5) web contained success: #fff on #23744d
PASS  4.80 (need 4.5) web contained info: #fff on #0277bd
PASS  5.04 (need 4.5) web MUI disabled contained: #625f6c on #e9e6ed
PASS  6.23 (need 4.5) web MUI disabled text/outlined on paper: #625f6c on #fff
PASS  5.78 (need 4.5) web MUI disabled text/outlined on canvas: #625f6c on #f7f6f8
PASS  5.04 (need 4.5) web NpvButton disabled (all variants): #625f6c on #e9e6ed
PASS  5.04 (need 4.5) web Tailwind disabled (asset-card, verify-cert): #625f6c on #e9e6ed
PASS  6.23 (need 4.5) web disabled icon buttons (delete): #625f6c on #fff
PASS  5.37 (need 4.5) web text.secondary / --muted on paper: #6b6977 on #fff
PASS  4.98 (need 4.5) web text.secondary / --muted on canvas: #6b6977 on #f7f6f8
PASS  5.51 (need 4.5) web .status.pending (--amber): #8f560f on #fff4e5
PASS 10.44 (need 4.5) web .btn / .npv-primary-action / public-primary: #fff on #720b73
PASS 13.87 (need 4.5) web .btn:hover: #fff on #520753
PASS  9.13 (need 4.5) web .btn.secondary:hover: #720b73 on #f6edf6
PASS  4.56 (need 4.5) web nav-link idle: #777482 on #fff
PASS  9.13 (need 4.5) web nav-link hover: #720b73 on #f6edf6
PASS  4.61 (need 4.5) web .npv-status-pending: #8b672e on #fbf1e2
PASS  4.60 (need 4.5) web .detail-tags span: #716b78 on #f4f1f6
PASS  9.41 (need 4.5) web bg-npv_purple text-[#F3F3F3]: #F3F3F3 on #720b73
PASS  9.71 (need 4.5) admin contained primary: #fff on #174d3c
PASS 13.42 (need 4.5) admin contained primary:hover (dark): #fff on rgb(16,53,42)
PASS  5.60 (need 4.5) admin NpvButton Primary:hover (primary.light): #fff on rgb(69,112,99)
PASS  8.07 (need 4.5) admin NpvButton Secondary:hover (secondary.light): #fff on rgb(69,83,79)
PASS 15.24 (need 4.5) admin NpvButton SecondaryOutline idle: #172923 on #fff
PASS  9.02 (need 4.5) admin text/outlined primary on paper: #174d3c on #f6f7f3
PASS  5.78 (need 4.5) admin contained error: #fff on #9e4f3b
PASS  5.37 (need 4.5) admin text error on paper: #9e4f3b on #f6f7f3
PASS  5.99 (need 4.5) admin contained warning: #fff on #8f560f
PASS  5.28 (need 4.5) admin MUI/NpvButton disabled contained: #56625a on #e6ebe5
PASS  6.38 (need 4.5) admin MUI disabled text/outlined on white: #56625a on #fff
PASS  5.93 (need 4.5) admin MUI disabled text/outlined on paper: #56625a on #f6f7f3
PASS  5.50 (need 4.5) admin text.secondary / --muted on white: #5f6c64 on #fff
PASS  5.12 (need 4.5) admin text.secondary / --muted on paper: #5f6c64 on #f6f7f3
PASS  5.50 (need 4.5) admin nav-link/settings-nav/MuiTab idle: #5f6c64 on #fff
PASS  8.43 (need 4.5) admin nav-link active/hover: #174d3c on #eaf1e8
PASS  9.71 (need 4.5) admin .btn.primary: #fff on #174d3c
PASS 12.46 (need 4.5) admin .btn.primary:hover: #fff on #103b2d
PASS  6.86 (need 4.5) admin .btn.secondary: #48604f on #fff
PASS  5.96 (need 4.5) admin .btn.ghost on white: #87584a on #fff
PASS  5.54 (need 4.5) admin .btn.ghost on paper: #87584a on #f6f7f3
PASS  5.73 (need 4.5) admin .btn.approve / manage-user Activate: #2b6a46 on #eaf4ec
PASS  4.92 (need 4.5) admin .btn.reject / manage-user Deactivate: #9e4f3b on #f8eae6
PASS  5.13 (need 4.5) admin .btn.review: #85601f on #fbf2e4
PASS  5.50 (need 4.5) admin DataGrid footer/pagination, table-foot: #5f6c64 on #fff
PASS  5.50 (need 4.5) admin DataGrid column header (sort): #5f6c64 on #fff
PASS  8.50 (need 4.5) admin auth-card text button hover: #174d3c on rgba(23,77,60,0.08)
PASS  9.71 (need 4.5) admin outlinedPrimary (index.css): #174d3c on #fff
```
