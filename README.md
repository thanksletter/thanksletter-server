# thanksletter-server

감사 편지 서비스 서버입니다. 감사 편지 API(`app/api/thanksletter`)와 관리자 API(`app/api/admin`)로 구성됩니다.

## 로컬 실행

설정 파일과 스키마는 비공개 저장소 `thanksletter/secret` 에서 관리하고, 이 저장소에 `secret` 서브모듈로 연결되어 있습니다. 빌드할 때 `secret/server/{앱}` 의 설정 파일이 각 앱의 resources 로 복사됩니다.

### 1. 저장소 받기

```bash
git clone --recurse-submodules https://github.com/thanksletter/thanksletter-server.git
```

이미 받은 저장소라면 서브모듈만 받습니다.

```bash
git submodule update --init
```

### 2. 로컬 MySQL, Redis 실행

`thanksletter/server-local-setting` 저장소의 docker compose 로 실행합니다. 접속 정보는 그 저장소의 README 를 확인합니다.

테이블은 `secret/server/schema.sql` 을 적용합니다. 컨테이너의 환경 변수로 접속하므로 계정과 비밀번호를 입력하지 않습니다. 이미 있는 테이블은 건너뜁니다.

```bash
docker exec -i thanksletter-mysql sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"' < secret/server/schema.sql
```

### 3. 환경 변수

저장소 최상위에 `.env` 를 만들고 팀에서 전달받은 암호화 키를 입력합니다. `.env` 는 git 에서 제외됩니다.

```
ENCRYPTION_PASSWORD=
ENCRYPTION_SALT=
SPRING_PROFILES_ACTIVE=local
```

### 4. 앱 실행

| 앱 | 포트 | 터미널 |
|---|---|---|
| 감사 편지 API | 8090 | `set -a; source .env; set +a; ./gradlew :app:api:thanksletter:bootRun` |
| 관리자 API | 8091 | `set -a; source .env; set +a; ./gradlew :app:api:admin:bootRun` |

IntelliJ 에서 실행할 때는 실행 설정에 아래 두 가지를 넣습니다.

- Active profiles: `local`
- Environment variables: `ENCRYPTION_PASSWORD`, `ENCRYPTION_SALT` (또는 `.env` 파일 지정)

관리자 API 의 카카오 로그인과 로그인 토큰 설정은 각자의 `app/api/admin/src/main/resources/application.yml` 에 둡니다.

## 테스트

```bash
./gradlew build
```

MySQL 과 Redis 는 Testcontainers 로 실행되므로 Docker 만 실행 중이면 됩니다. 테스트 설정은 `secret/server/{앱}/application-test.yml` 이 복사되고, 테이블은 `secret/server/schema.sql` 로 생성합니다.

## 설정을 변경할 때

- 설정 파일은 `secret` 저장소에서 변경하고 커밋한 뒤, 이 저장소에서 서브모듈이 가리키는 커밋을 갱신합니다.
- 민감한 값은 평문으로 넣지 않고 `ENC(...)` 로 암호화합니다.
- 같은 이름의 파일이 앱 resources 에 있으면 그 파일을 우선 사용합니다. 각자 다른 값을 쓰고 싶을 때만 git 에서 제외된 파일로 둡니다.
