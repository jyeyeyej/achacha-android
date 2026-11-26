# 아차차 최소 HTTPS 중계 서버

## 선택 이유

2026-11-25 재검증에서 경기 API는 HTTPS를 지원했지만 서울 `ws.bus.go.kr`의 HTTPS 연결은 실패했다. 또한 정적 공공데이터 인증키를 APK에 넣으면 추출할 수 있다. 따라서 앱은 공공 API를 직접 호출하지 않고, 인증키를 서버에만 보관하는 최소 중계 방식을 사용한다.

```text
Android 앱 ── HTTPS ──> 아차차 중계 서버 ── HTTP/HTTPS ──> 서울/경기 공식 API
```

중계 서버는 다음 세 기능만 허용한다.

- `GET /v1/stops?region=SEOUL|GYEONGGI&query=...`
- `GET /v1/routes?region=...&stopId=...&publicNumber=...`
- `GET /v1/arrivals?region=...&stopId=...&routeId=...&stopOrder=...`

공공데이터 인증키, 상위 요청 URL, 원본 응답 전문은 로그에 남기지 않는다. 응답은 서울·경기 공통 JSON으로 정규화하며 차량 ID를 보존한다. 15초 캐시와 IP당 분당 60회 제한을 적용한다.

## 로컬 검증

프로젝트 루트 `.env`의 `DATA_GO_KR_SERVICE_KEY`를 사용한다.

```powershell
npm run test:relay
npm run relay
```

기본 바인딩은 `127.0.0.1:8787`이다. 로컬 서버는 HTTP이므로 Android 앱의 운영 설정으로 사용할 수 없으며, 앱은 `https://` 주소만 저장한다.

## 배포 조건

`relay/Dockerfile`은 Node 내장 모듈만 사용하는 컨테이너다. Cloud Run 같은 관리형 컨테이너에 배포할 때 다음 환경변수/비밀을 설정한다.

- `DATA_GO_KR_SERVICE_KEY`: Secret Manager 등 비밀 저장소 사용
- `ACHACHA_RELAY_TOKEN`: 길고 임의적인 접근 토큰. 앱에는 공공데이터 키 대신 이 토큰만 사용자 설정으로 저장
- `HOST=0.0.0.0`, `PORT=8080`

비루프백 주소에서 토큰 없이 시작하면 서버가 실행을 거부한다. 배포 시 최소 인스턴스는 0으로 두고 예산 알림, 요청량 모니터링, 키 회전 절차를 설정한다. Cloud Run은 기본 HTTPS URL을 제공하며 요청 기반 과금에는 월 무료 구간이 있지만, 무료를 보장하지 않고 리전·송신량·사용량에 따라 과금될 수 있다.

## 운영상 남은 일

이 저장소에서는 외부 클라우드 계정에 배포하지 않았다. 실제 Galaxy Z Flip4에서 사용하려면 중계 서버를 배포한 뒤 앱의 `연결 설정`에 HTTPS URL과 접근 토큰을 입력해야 한다. 공개 서비스로 확대할 경우 단일 공유 토큰 대신 사용자 인증, WAF/더 강한 호출 제한, 관측성 및 장애 대응이 필요하다.
