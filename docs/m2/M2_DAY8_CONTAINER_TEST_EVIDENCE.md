# M2 Day 8 — Container OCR & Upload Verification Evidence

Branch: `feat/m2-day8`

## 1. Synthetic Demo Pack Integrity (verified locally)

| File | Size (bytes) | SHA-256 | Purpose |
| --- | ---: | --- | --- |
| `sample-data/m2/inst001_fire_noc_valid.pdf` | 1,138 | `65d287c2e0586c686aa93a115f15b346fd2743d02454e5215d35a1f2e754e3d8` | Valid `FIRE_NOC` digital PDF (`NOC/2026/FIRE-0012`, `15-01-2026` to `14-01-2028`) |
| `sample-data/m2/inst001_fire_noc_expired.pdf` | 1,122 | `a2df664031dba021a37dacd35330bb8265c38dcb2036c521ed785051bbe23c7c` | Expired `FIRE_NOC` PDF (`Valid Upto: 31-12-2024`) |
| `sample-data/m2/inst001_fire_noc_mismatch_name.pdf` | 1,170 | `464d52950c33e568935eddb5a7364fb445050ae68fb47f533bc909b7f416beb6` | Mismatched institution name (`Bharat Polytechnic and Engineering College`) |
| `sample-data/m2/inst001_fire_noc_duplicate.pdf` | 1,138 | `65d287c2e0586c686aa93a115f15b346fd2743d02454e5215d35a1f2e754e3d8` | Exact byte-for-byte duplicate of `inst001_fire_noc_valid.pdf` |
| `sample-data/m2/inst001_fire_noc_blurry_scan.png` | 243,172 | `77454b1226e08625c5270a98adf45083c0067e083e5e45645696e1ae7049407a` | Low-contrast, blurred raster scan PNG (`640x420`) |

- Exact duplicate check confirmed: `inst001_fire_noc_valid.pdf` and `inst001_fire_noc_duplicate.pdf` share identical SHA-256 digests (`65d287c2...`).
- Binary handling guarded by `sample-data/m2/.gitattributes` (`*.pdf binary`, `*.png binary`).

## 2. Container Upload Verification Script

Run against a Docker-enabled host:

```bash
docker compose --env-file .env.docker -f compose.m3.yaml -f compose.m2.yaml up -d --build
JWT_TOKEN="<jwt>" APPLICATION_ID="1" sh backend/scripts/verify-ocr-container.sh
```

Unit test check (run in CI / Maven environment):

```bash
mvn -f backend/pom.xml test -Dtest=TesseractOcrServiceLinuxPathTest
```

## 3. Environment Note

> `docker` and `mvn` are not installed on `PATH` in this local Windows environment. The Dockerfile, `compose.m2.yaml` overlay, Java unit test (`TesseractOcrServiceLinuxPathTest`), and `backend/scripts/verify-ocr-container.sh` are ready to execute in a Docker/Maven-enabled environment or CI pipeline.
