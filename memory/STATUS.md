# 지금 상태

- 갱신: 2026-12-27
- 하는 일: 볼트 0.2.0(첫 정식판) 발행
- 된 것: 새 화면, 전체 보안 점검, Galaxy S24+에서 여섯 가지 확인(열기, QR, 백업, 크롬과 네이버 카페 자동 채우기, 패스키). 단위 시험 222개 통과
- 확인하지 않은 것: 삼성 인터넷과 다른 브라우저, 덮는 창 막기를 실제 폰에서, 실제 트래픽 감시, 스마트 스위치 기기 이전, 보안 칩이 없는 폰. 표는 docs/testing/TEST_MATRIX.md
- 다음: 삼성 패스에서 옮겨오기, 파일 첨부, 영어 화면(README 로드맵). 시킬 때만 한다
- 막힌 곳: 기기 이전은 갤럭시 2대가 있어야 본다
- 발행 방법: 시험 → scripts/make-security-status.ps1 → 커밋 → assembleRelease → git gate test, git gate review → 커밋 → main → 태그 push → Release에 APK와 SHA256SUMS
- 서명 키는 저장소 밖에 있고 local.properties의 pvm.signing이 가리킨다
