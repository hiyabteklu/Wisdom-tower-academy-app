# Home banner: gold giveaway script (2027-01-01)

Live Supabase changes (project amieczmpqrvavzjikbdi), migration `home_banner_gold_giveaway`:
- `home_banner` (id 1): `script` replaced with a 5-scene gold-on-black giveaway. `enabled` left unchanged (false).
- New table `bak_home_banner_20270101` (RLS on, no policies) holds the previous row.

Restore:
`update home_banner set script = (select script from bak_home_banner_20270101 where id = 1) where id = 1;`

Trial days shown: Grade 9-12 20, Freshman 10, Remedial 10, ECE years 1-5 5. The banner only shows text; it does not grant trials.
