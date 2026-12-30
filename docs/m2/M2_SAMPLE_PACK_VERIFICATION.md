# M2 Sample Pack Verification Output (Day 10)

Command executed:

```text
python backend/scripts/verify-sample-pack.py
```

Observed output:

```text
OK  inst001_fire_noc_valid.pdf              1138 bytes  sha256=65d287c2e0586c686aa93a115f15b346fd2743d02454e5215d35a1f2e754e3d8
OK  inst001_fire_noc_expired.pdf            1122 bytes  sha256=a2df664031dba021a37dacd35330bb8265c38dcb2036c521ed785051bbe23c7c
OK  inst001_fire_noc_mismatch_name.pdf      1170 bytes  sha256=464d52950c33e568935eddb5a7364fb445050ae68fb47f533bc909b7f416beb6
OK  inst001_fire_noc_duplicate.pdf          1138 bytes  sha256=65d287c2e0586c686aa93a115f15b346fd2743d02454e5215d35a1f2e754e3d8
OK  inst001_fire_noc_blurry_scan.png      243172 bytes  sha256=77454b1226e08625c5270a98adf45083c0067e083e5e45645696e1ae7049407a
OK  duplicate SHA-256 matches valid PDF
PASS: all 5 M2 synthetic fixtures verified
```

Visual contact sheet: [assets/m2-demo-pack-preview.png](assets/m2-demo-pack-preview.png) (synthetic fixture overview, not a live UI screenshot).
