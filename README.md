# HackNyang PVC · Volt · 볼트

**서버에 가입하지 않고 휴대폰 안에서 비밀번호를 관리합니다.**

[다운로드 v0.2.0](https://github.com/hacknyang-back/Password-Vault-Center-PVC/releases/tag/v0.2.0)　·　Android 8+　·　[English](README.en.md)

**빠른 시작**　APK 해시와 릴리스의 서명 인증서를 각각 대조한 뒤 설치하고 임시 설치 권한을 끄세요.

시험 계정으로 금고를 잠근 뒤 지문과 자동 채우기를 확인하고 기기 이전에 필요한 복구 절차를 살펴보세요.

<p align="center"><img src="docs/screenshots/home.png" width="218" alt="HackNyang PVC · Volt · 볼트 — 서버에 가입하지 않고 휴대폰 안에서 비밀번호를 관리합니다."></p>

<details>
<summary><strong>설치 파일과 SHA-256</strong></summary>

#### [v0.2.0](https://github.com/hacknyang-back/Password-Vault-Center-PVC/releases/tag/v0.2.0) · 2026-12-27 UTC

- [volt-0.2.0.apk](https://github.com/hacknyang-back/Password-Vault-Center-PVC/releases/download/v0.2.0/volt-0.2.0.apk)  
  SHA-256 `55284140484dc646c931472a2678fbfa59e73d4bd72cddfaacdf29b233efa979`

[SHA256SUMS](https://github.com/hacknyang-back/Password-Vault-Center-PVC/releases/download/v0.2.0/SHA256SUMS)

실행 전 받은 파일의 SHA-256을 위 값과 대조하세요.

</details>

<details>
<summary><strong>검증 결과와 한계 · 개발 기록</strong></summary>

단위 시험 222건과 S24+의 인증 기능을 확인했습니다. 다른 기기로 이전하거나 기종별 속도를 비교하지 않았습니다.

[설치·사용](https://github.com/hacknyang-back/Password-Vault-Center-PVC/blob/a4283a470e88e185c14458f4270f1b0d9971c2a1/README.md) · [검증](https://github.com/hacknyang-back/Password-Vault-Center-PVC/blob/a4283a470e88e185c14458f4270f1b0d9971c2a1/docs/testing/TEST_MATRIX.md) · [개발 기록](https://github.com/hacknyang-back/Password-Vault-Center-PVC/blob/a4283a470e88e185c14458f4270f1b0d9971c2a1/memory/LOG.md) · [계획·남은 검증](https://github.com/hacknyang-back/Password-Vault-Center-PVC/blob/a4283a470e88e185c14458f4270f1b0d9971c2a1/memory/STATUS.md)

</details>

---

> **상세 사용법과 개발 기록**

<p align="center">
  <img src="docs/images/mascot.png" alt="볼트: 금고 앞에 앉은 HackNyang 고양이" width="180">
</p>

<h1 align="center">볼트 · HackNyang PVC</h1>
<p align="center"><b>Password Vault Center</b></p>
<p align="center">회원가입도, 우리 서버도 없이 내 폰 안에만 두는 한국어 비밀번호 금고</p>

<p align="center">
  <img alt="version" src="https://img.shields.io/badge/version-0.2.0-2563eb">
  <img alt="Android" src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3ddc84">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7f52ff">
  <img alt="backup" src="https://img.shields.io/badge/backup-KDBX%204%20(KeePass)-0f766e">
  <img alt="tests" src="https://img.shields.io/badge/unit%20tests-222%2C%200%20failed-16a34a">
  <img alt="lang" src="https://img.shields.io/badge/한국어-기본-f59e0b">
</p>

<p align="center">
  <a href="#주요-기능">주요 기능</a> ·
  <a href="#아키텍처">아키텍처</a> ·
  <a href="#화면">화면</a> ·
  <a href="#검증-기록">검증 기록</a> ·
  <a href="#security--trust">Security &amp; Trust</a> ·
  <a href="#로드맵">로드맵</a> ·
  <a href="#빠른-시작">빠른 시작</a>
</p>

볼트는 부모님도 쓸 수 있게 만든 안드로이드 비밀번호 금고예요. 비밀번호는 폰 안에서 암호화되어 폰의 보안 칩 열쇠와 묶이고, 회사 서버에 올라가지 않아요. 백업은 누구나 열 수 있는 표준 KeePass(KDBX) 파일이라서, 볼트가 사라져도 복구 카드만 있으면 KeePassXC 같은 다른 프로그램으로 되살릴 수 있어요.

> [!NOTE]
> `0.2.0`은 첫 정식판이에요. 전체 보안 점검을 하고 Galaxy S24+에서 직접 써 본 뒤에 냈어요. 쓰기 시작할 때 **복구 카드와 백업을 먼저 만들어 두세요.** 앱 안에도 같은 안내가 있어요. 예전 이름은 금고냥이었고, 저장소 이름 PVC는 제품군 안에서 쓰는 이름이에요.

<p align="center"><img src="docs/screenshots/home.png" alt="금고 목록 화면: 최근 7일 동안 쓴 것, 나머지로 묶인 시험용 항목" width="300"></p>

## 주요 기능

| 영역 | 하는 일 | 쓰는 것 | 상태 |
|---|---|---|---|
| 금고 | 로그인, 생활 비밀번호, 기기, 비밀 메모, 카드, 신분증, 와이파이 7종류. 초성 검색, 즐겨찾기, 최근 쓴 것 묶음 | AES-256-GCM, Argon2id | 구현, Galaxy S24+ 확인 |
| 잠금 | 금고 비밀번호 + 폰 보안 칩(StrongBox/TEE) 열쇠, 지문으로 열기, 앱을 벗어나면 바로 잠금 | Android Keystore, BiometricPrompt | 구현, Galaxy S24+ 확인 |
| 비밀번호 만들기 | 강하게, 읽기 쉽게(단어 조합), 입력 쉽게, 숫자만. 강도 막대 | SecureRandom | 구현 |
| 2단계 인증 코드 | 사이트의 설정 키나 QR 코드로 등록하면 6자리 코드를 보여 줌 | RFC 6238 TOTP, CameraX + ZXing | 구현, Galaxy S24+ 확인 |
| 자동 채우기 | 다른 앱과 브라우저의 로그인 칸에 "볼트로 채우기". 알려진 브라우저가 말한 https 주소만 확실하다고 보고, 나머지는 경고 | Android Autofill | 구현, Galaxy S24+의 크롬과 네이버 카페 앱에서 확인 |
| 패스키 | 크롬, 삼성 인터넷 같은 브라우저의 https 사이트에서 패스키 만들기와 로그인 | Credential Manager, ES256 | 구현, Galaxy S24+의 크롬과 시험 사이트(webauthn.io)에서 확인 |
| 비밀번호 점검 | 약한, 겹치는, 1년 넘게 그대로인 비밀번호를 폰 안에서 찾음 | 폰 안 계산 | 구현 |
| 유출 확인 | 누를 때만. 비밀번호 지문(SHA-1)의 앞 5글자만 보내고 비교는 폰 안에서 | Have I Been Pwned 범위 조회 | 구현 (에뮬레이터 확인) |
| 해킹 사고, 2단계 인증 소식 | 공개 목록 전체를 내려받아 폰 안에서 비교. 사고 뒤 안 바꾼 비밀번호, OTP를 켤 수 있는 사이트 | HIBP 사고 목록, 2FA Directory | 구현 (에뮬레이터 확인) |
| 백업과 복구 | KDBX 백업 파일 + 종이 복구 카드. 복구 연습, 이전 금고로 되돌리기, 손상된 금고 되살리기 | kotpass, Bouncy Castle | 구현, KeePassXC·KeePassDX로 열림 확인 |
| 드라이브 자동 백업 | 구글 드라이브 같은 곳에 파일 하나를 정해 두면 바뀐 게 있을 때 잠글 때마다 덮어쓰고 다시 읽어 확인 | SAF | 구현 (한쪽 방향 백업) |
| 옮겨오기 | 크롬, 삼성 인터넷, 엣지, 파이어폭스, 비트워든, 1Password, 라스트패스 CSV. 옮기지 못한 칸은 이름과 개수를 보여 줌 | 폰 안 처리 | 구현 |
| 사이트 아이콘, 바꾸러 가기 | 아이콘은 켤 때만 각 사이트에서 직접 받음. 사이트의 비밀번호 바꾸기 화면 열기 | `/.well-known/change-password` | 구현 |

아직 없는 것: 여러 폰 사이 양방향 동기화, 공유, 이메일 별칭, 은행 앱 전용 OTP, 삼성 패스 암호화 내보내기(.spass) 읽기, 영어 화면. 알려진 한계는 [docs/testing/TEST_MATRIX.md](docs/testing/TEST_MATRIX.md)에 있어요.

## 아키텍처

```
┌──────────────── 폰 (com.hacknyang.pvm) ────────────────┐
│ Compose 화면 (ui/)        자동 채우기·패스키 (autofill/) │
│          │                          │                    │
│          ▼                          ▼                    │
│ VaultSession (session/)  ── 금고를 열고 닫는 단 한 곳     │
│   │  암호화 (crypto/): Argon2id → AES-256-GCM            │
│   │  열쇠 (keys/): Keystore StrongBox/TEE, 지문 열쇠      │
│   ▼                                                      │
│ noBackupFilesDir/vault  (원자적 저장, 손상 감지)          │
│ 백업 (backup/): KDBX 4 ── 사용자가 고른 곳(SAF)           │
└──────────────────────────────────────────────────────────┘
        누를 때만 인터넷: 유출 확인(5글자), 공개 목록, 아이콘
```

- 금고를 여는 코드는 `VaultSession` 한 곳뿐이고, 화면은 암호화를 직접 하지 않아요.
- 암호화, 금고 파일, KDBX 처리는 순수 Kotlin이라 PC에서 단위 테스트로 검증해요.
- 우리 서버는 없어요. 금고와 비밀번호를 밖으로 보내는 코드가 없고, 인터넷은 사용자가 누르는 기능에만 써요.
- 화면 캡처 막기(FLAG_SECURE), 앱을 벗어나면 즉시 잠금, 키보드 학습 막기, 복사 30초 뒤 지우기 시도.

자세한 구조는 [ARCHITECTURE.md](docs/architecture/ARCHITECTURE.md), 결정 기록은 [DECISIONS.md](docs/architecture/DECISIONS.md), 위협 모델은 [THREAT_MODEL.md](docs/architecture/THREAT_MODEL.md)에 있어요.

## 화면

| 잠금 | 금고 목록 |
|---|---|
| <img src="docs/screenshots/locked.png" width="260" alt="잠금 화면: 둥근 볼트 그림과 지문으로 열기 단추"> | <img src="docs/screenshots/home.png" width="260" alt="금고 목록: 최근 쓴 것과 나머지로 묶인 항목들"> |
| 앱을 벗어나면 바로 이 화면으로 | 최근 쓴 것과 나머지로 묶고, 줄마다 바로 복사 |

| 항목 보기 | 비밀번호 만들기 |
|---|---|
| <img src="docs/screenshots/item.png" width="260" alt="로그인 항목: 아이디, 가려진 비밀번호, 비밀번호 바꾸러 가기"> | <img src="docs/screenshots/generator.png" width="260" alt="비밀번호 만들기: 만든 비밀번호와 길이 막대"> |
| 칸을 누르면 복사, 사이트의 비밀번호 바꾸기 화면으로 바로 | 숫자와 기호를 다른 색으로 |

| 보안 | 자동 채우기 |
|---|---|
| <img src="docs/screenshots/security.png" width="260" alt="보안 화면: 손볼 비밀번호의 수와 점검 목록"> | <img src="docs/screenshots/autofill.png" width="260" alt="다른 앱의 로그인 칸에 채울 항목을 고르는 화면"> |
| 살펴본 것과 손볼 것의 수만 적음 | 확실한 것과 맞을 수 있는 것을 나눔 |

이 그림들은 2026-12-27에 0.2.0의 앱 코드를 PC에서 그린 것이에요(Robolectric). 실제 폰에서 찍은 사진이 아니라서 글꼴이나 위아래 막대가 조금 다를 수 있어요. 계정은 모두 가짜예요. 화면을 어떻게 정했는지는 [ADR-027](docs/architecture/DECISIONS.md)에 있어요.

## 검증 기록

| 단계 | 일자 · 커밋 | 결과 |
|---|---|---|
| 암호화·금고 파일·KDBX 기술 검증 | 2026-12-10 ~ 11 | PC 단위 테스트, 변형 입력 6만 건 거부 |
| Galaxy S24+ 실기기: 보안 칩 묶임, 지문, 재부팅·업데이트 유지 | 2026-12-11 ~ 12 | 통과 |
| KeePassXC(PC)·KeePassDX(폰)로 백업 열기 | 2026-12-12 | 통과 |
| 15개 기능 추가 (종류, OTP, 자동 채우기, 패스키, 유출 확인 등) | 2026-12-13 · `4a11c69` ~ `3a6428c` | 단위 테스트 179개 통과, 에뮬레이터 확인 |
| 화면 디자인 새로 (밝은 바탕, 파랑 기본색, 옅은 초록 안전 표시) | 2026-12-13 · `4f8cba1` ~ `d4545cf` | 에뮬레이터와 S24+에서 화면 확인, 코드 점검(lint) 오류 0 |
| 화면을 상용 앱의 크기와 색으로 다시, 이름을 볼트로 | 2026-12-27 · 0.2.0 | 43가지 화면을 밝게, 어둡게, 작은 폰과 큰 글씨로 그려 확인 |
| 전체 보안 점검과 고치기 ([기록](docs/security/2026-12-27-full-review.md)) | 2026-12-27 · 0.2.0 | 단위 테스트 222개 가운데 실패 0, 부품의 알려진 약점 0 |
| Galaxy S24+ (Android 17): 지문으로 열기, QR 찍기, 백업, 자동 채우기(크롬, 네이버 카페), 패스키([표](docs/testing/TEST_MATRIX.md)) | 2026-12-27 · 0.2.0 | 여섯 가지 통과. 자동 채우기와 패스키는 처음에 실패해서 고친 뒤 다시 확인 |

검증하지 않은 것: 삼성 인터넷과 다른 브라우저의 자동 채우기, 다른 앱이 화면 위에 덮는 창 막기를 실제 폰에서, 실제 네트워크 트래픽 감시, 스마트 스위치 기기 이전(갤럭시 2대 필요), 보안 칩이 없는 폰, Galaxy S24+ 말고 다른 폰. 전체 표는 [TEST_MATRIX.md](docs/testing/TEST_MATRIX.md)에 있어요.

## Security &amp; Trust

앱의 **보안 탭 > 볼트는 이렇게 지켜요**에 나오는 자료와 같은 내용이에요. 대상: 0.2.0, 2026-12-27, 단위 테스트 222개 모두 통과. 폰에서 확인한 것은 날짜를 함께 적었고, 12월 12일의 것은 개발판이에요.

**확인됨 10 · 확인 중 2 · 막힘 1 · 실패 0**

| 분야 | 무엇을 | 어떻게 | 결과 |
|---|---|---|---|
| 암호화 | 표준 시험 값으로 암호 계산이 맞는지, 파일을 한 글자만 바꿔도 열리지 않는지 | PC 자동 테스트, Galaxy S24+ (12월 12일)에서도 실행 | 확인됨 |
| 잠금과 비밀번호 | 쉬운 비밀번호 거부, 틀리면 기다리게 하기, 강제 종료해도 기다림 유지 | PC 자동 테스트, Galaxy S24+ (12월 12일) | 확인됨 (남은 것: 재부팅 뒤 기다림 유지) |
| 폰 보안 칩 | 금고 비밀번호가 보안 칩의 열쇠와 묶이는지, 비밀번호만으로는 안 열리는지, 재부팅·앱 업데이트 뒤에도 유지되는지 | Galaxy S24+ (보안 칩 StrongBox, 12월 12일) | 확인됨 (남은 것: 보안 칩이 없는 폰, 잠금 화면 방식을 바꾼 뒤) |
| 지문 | 지문 없이는 지문용 열쇠를 못 씀, 새 지문을 등록하면 지문 열기가 꺼지고 비밀번호로 다시 켬 | Galaxy S24+ (12월 12일) | 확인됨 |
| 정보가 새는 길 | 화면 캡처 막힘, 키보드 학습 막힘, 복사 30초 뒤 지우기 시도 | Galaxy S24+ (12월 12일, 화면 캡처와 최근 앱 화면은 12월 27일에 다시), 전체 코드 점검 (12월 27일) | 확인 중 (남은 것: 다른 앱이 화면 위에 덮는 창 막기를 실제 폰에서, 키보드 앱의 클립보드 기록) |
| 자동 채우기와 패스키 | 제 칸에만 채우기, 가짜 사이트에 채우지 않기, 확실하지 않으면 경고하기, 패스키를 만들고 그것으로 로그인하기 | PC 자동 테스트, 전체 코드 점검, Galaxy S24+의 크롬과 네이버 카페 앱, 패스키 시험 사이트 (12월 27일) | 확인됨 (남은 것: 삼성 인터넷과 다른 브라우저, 다른 앱의 로그인 화면) |
| 우리 서버 없음 | 금고와 비밀번호를 보내는 코드가 없음. 인터넷은 누를 때만: 유출 확인(지문 앞 5글자만), 공개 목록 내려받기, 사이트 아이콘(켤 때만) | 전체 코드 점검 (12월 27일), PC 자동 테스트(보내는 값이 5글자뿐인지), 에뮬레이터에서 기능 확인 | 확인 중 (남은 것: 실제로 오가는 내용을 따로 감시해 확인하기(트래픽 기록)) |
| 저장과 손상 대비 | 저장 중 어느 단계에서 끊겨도 금고가 열림, 앱과 자동 채우기가 함께 저장해도 잃지 않음, 손상된 금고를 백업으로 되살림 | PC 자동 테스트 (끊김을 일부러 만들어 봄) | 확인됨 (남은 것: 실제 전원 끊김) |
| 백업 | 백업 파일을 PC의 KeePassXC와 폰의 KeePassDX가 복구 암호로 엶, 만든 백업을 다시 열어 모든 칸을 비교 | PC, Galaxy S24+ (12월 12일) | 확인됨 (남은 것: USB와 클라우드 저장 위치) |
| 복구 | 백업 파일과 복구 카드로 새 비밀번호를 정해 되살림, 복구 연습, 이전 금고로 되돌리기 | PC 자동 테스트, 에뮬레이터 | 확인됨 (남은 것: Galaxy S24+에서 복구 연습, 손상된 금고 되살리기) |
| 이상한 파일 막기 | 망가지거나 일부러 꾸민 금고 파일·백업 파일을 거부 | PC 자동 테스트 (변형 입력 6만 건) | 확인됨 (남은 것: 폰의 XML 읽기 부품에서 다시 확인) |
| 기기 이전 | 스마트 스위치로 다른 폰에 금고가 넘어가지 않는지 | 갤럭시 2대 필요 | 막힘 |
| 사용한 부품 | 앱에 든 부품에 알려진 약점이 있는지, KeePass 부품의 빈틈을 볼트가 직접 보완 | 공개 약점 목록(OSV)과 비교 (12월 27일), 코드 점검 | 확인됨 |

고친 문제:

- 새 복구 카드를 만든 뒤에도 옛 카드로 열리는 백업만 남던 문제를 고쳤어요. 이제 다시 백업하라고 알려요.
- 비밀번호를 지웠다가 같은 것을 다시 넣으면 백업이 만들어지지 않던 문제를 고쳤어요.
- 저장 공간이 꽉 찼을 때 금고 비밀번호를 바꾸면 새 비밀번호로 열리지 않을 수 있던 문제를 고쳤어요.
- 옮겨올 때 겹치는 항목으로 보고 2단계 인증 키나 메모를 버리던 문제를 고쳤어요.
- 보안 화면의 목록에서 항목을 열면 예전 내용이 열릴 수 있던 문제를 고쳤어요.
- 언제 바꿨는지 모르는 비밀번호까지 '사고 뒤에 바꿨다'고 보던 것을 고쳤어요.
- 어떤 앱에서는 비밀번호가 글자가 보이는 아이디 칸에도 들어가던 문제를 고쳤어요.
- 패스키를 저장할 곳에 볼트가 나오지 않던 문제를 고쳤어요.
- 유출 확인이 서버의 이상한 답을 받으면 '유출 없음'으로 보이던 것을 '확인하지 못했어요'로 고쳤어요.
- 메모 끝에 줄바꿈이 있으면 백업이 만들어지지 않던 문제를 고쳤어요.
- 앱을 켜 둔 채 자동 채우기나 패스키로 저장하면 한쪽 내용이 사라질 수 있던 문제를 고쳤어요.
- 자동 채우기가 다른 앱이 말한 주소를 그대로 믿던 것을, 알려진 브라우저가 말할 때만 믿도록 고쳤어요.
- 금고 파일이 손상됐을 때 앱 안에서 백업으로 되살릴 수 있게 했어요.
- 백업 파일 끝부분이 바뀐 것을 KeePass 부품이 못 잡던 문제를 찾아, 볼트가 직접 확인하도록 고쳤어요.
- KeePass 부품이 따로 갖고 있던 비밀번호 계산을 검증된 라이브러리로 바꿨어요.
- 이상하게 꾸민 백업 파일을 읽을 때 생길 수 있는 문제를 미리 거부하도록 고쳤어요.
- 비밀번호가 실제로 바뀐 기록만 남기도록 백업 가져오기를 고쳤어요.
- 열기 전에도 금고 파일 손상을 알아챌 수 있게 고쳤어요.

무엇이 왜 문제였고 어떻게 고쳤는지는 [2026-12-27 전체 보안 점검](docs/security/2026-12-27-full-review.md)에 하나씩 적었어요.

| 어디서 보나 | 위치 |
|---|---|
| 앱 안 | 보안 탭 > 볼트는 이렇게 지켜요 |
| 공개 자료(JSON) | [app/src/main/assets/security_status.json](app/src/main/assets/security_status.json) |
| 자료 원본 | [docs/testing/security_status.source.json](docs/testing/security_status.source.json) |
| 상세 검증표 | [docs/testing/TEST_MATRIX.md](docs/testing/TEST_MATRIX.md) |
| 생성 스크립트 | [scripts/make-security-status.ps1](scripts/make-security-status.ps1) |

실기기 원본 기록과 화면 증거는 개인 정보가 섞일 수 있어 저장소에 올리지 않아요.

## 로드맵

| 단계 | 작업 | 상태 |
|---|---|---|
| 1 | 암호화·금고 파일·KDBX 기술 검증 | 완료 |
| 2 | 금고, 잠금, 지문, 백업, 복구 카드, 복구 | 완료 |
| 3 | 서버 없이 되는 기능 15개 (OTP, 자동 채우기, 패스키, 유출 확인 등) | 완료 |
| 4 | 상용 수준 화면 디자인 다듬기 (2026-12-27, [ADR-027](docs/architecture/DECISIONS.md)) | 완료 |
| 5 | 전체 보안 점검, 부품 약점 확인 (2026-12-27, [기록](docs/security/2026-12-27-full-review.md)) | 완료 |
| 6 | 실제 폰에서 지문, QR 찍기, 패스키, 자동 채우기 확인하고 0.2.0 내기 (2026-12-27) | 완료 |
| 7 | 삼성 패스에서 옮겨오기, 파일 첨부, 영어 화면 | 다음 |
| 8 | 실제 트래픽 감시, 부품 목록(SBOM) | 예정 |
| - | 라이선스를 Apache-2.0으로 정하고 앱에 든 부품의 라이선스 확인 (2026-12-25, [ADR-026](docs/architecture/DECISIONS.md)) | 완료. 앱 안에서도 볼 수 있음(설정 > 사용한 부품과 라이선스) |
| 9 | 개인정보 처리방침, 서명, Google Play 출시 | 예정 |

## 빠른 시작

### APK 받기

1. [Releases](https://github.com/hacknyang-back/Password-Vault-Center-PVC/releases/latest)에서 `volt-0.2.0.apk`를 폰으로 받아요.
2. 받은 파일을 눌러 설치해요. Play 스토어 밖의 앱이라서, 받은 브라우저나 파일 앱에 "이 출처 허용"을 한 번 켜야 해요. 설치한 뒤에는 다시 꺼 두세요.
3. 금고 비밀번호를 정하고, **복구 카드와 백업을 먼저 만든 다음** 비밀번호를 넣으세요.

받은 파일이 진짜인지 PC에서 볼 수 있어요. 첫 줄의 값은 함께 올린 `SHA256SUMS`와 같아야 하고, 둘째 줄의 인증서 SHA-256은 아래 값이어야 해요(`apksigner`는 Android SDK에 들어 있어요).

```powershell
Get-FileHash volt-0.2.0.apk -Algorithm SHA256
apksigner verify --print-certs volt-0.2.0.apk
```

```
3f68afc0234eb42607fe68ee595bb34093440759ca6af55280eb98d1f9dcbc46
```

### 소스에서 빌드하기

빌드한 개발판은 서명이 달라서, 위의 APK 위에 덮어 설치할 수 없어요.

```powershell
git clone https://github.com/hacknyang-back/Password-Vault-Center-PVC.git
cd Password-Vault-Center-PVC
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

- JDK 17 이상(Android Studio 번들 JDK 권장), Android SDK 37이 필요해요.
- 처음 열면: 금고 비밀번호 정하기 → 복구 카드 적어 두기 → (원하면) 지문 켜기.
- 자동 채우기와 패스키는 볼트 **설정 > 자동 채우기**에서 폰 설정으로 가서 볼트를 고르면 켜져요.

> [!IMPORTANT]
> 복구 카드와 백업을 먼저 만들어 두세요. 복구 카드를 잃어버리고 금고 비밀번호도 잊으면 아무도(볼트도) 금고를 열 수 없어요. 그게 이 앱이 안전한 이유예요.

## 문서

| 문서 | 내용 |
|---|---|
| [ARCHITECTURE.md](docs/architecture/ARCHITECTURE.md) | 구조와 데이터 흐름 |
| [DECISIONS.md](docs/architecture/DECISIONS.md) | 설계 결정 기록 (ADR) |
| [THREAT_MODEL.md](docs/architecture/THREAT_MODEL.md) | 무엇을 막고 무엇은 못 막는지 |
| [KDBX_MAPPING.md](docs/architecture/KDBX_MAPPING.md) | 금고 항목과 KeePass 백업의 대응 |
| [TEST_MATRIX.md](docs/testing/TEST_MATRIX.md) | 검증 항목과 결과 |
| [2026-12-27-full-review.md](docs/security/2026-12-27-full-review.md) | 전체 보안 점검: 무엇이 문제였고 어떻게 고쳤나 |

## 라이선스

[Apache License 2.0](LICENSE)이에요. 누구나 무료로 쓰고, 고치고, 나눠 줄 수 있어요. 나눠 줄 때는 `LICENSE`와 [NOTICE](NOTICE)를 함께 넣고, 고친 파일에는 고쳤다고 적어 주세요. 앱에 들어 있는 다른 사람의 부품은 자기 라이선스를 그대로 따라요([THIRD-PARTY.txt](app/src/main/assets/THIRD-PARTY.txt)). HackNyang과 볼트 이름, 고양이 그림은 이 라이선스에 들어 있지 않아요([이름과 그림](BRAND.md)).
