# Trip Archive - 여행 계획 및 기록 공유 플랫폼

## 👥 팀원 소개

| 팀원   | 역할                                             |
| ------ | ------------------------------------------------ |
| 윤예솔 | Frontend Leader, UI/UX Design, Client Logic      |
| 하윤철 | Backend Leader, Database Design, API Development |

## 📋 프로젝트 개요

Trip Archive는 여행을 계획하고, 다녀온 여행의 추억을 기록하며 다른 사용자와 공유할 수 있는 통합 여행 플랫폼입니다. 실시간 동시 편집 기능을 통해 친구들과 함께 여행을 계획할 수 있으며, 직관적인 UI/UX로 편안한 사용자 경험을 제공합니다.

## 🚀 주요 기능

### 🗺️ 여행 계획 (Trip Planning)

- **Drag & Drop 일정 관리**: 간편한 드래그 앤 드롭으로 여행 경로와 순서를 편집
- **실시간 동시 편집**: WebSocket을 활용하여 여러 사용자가 동시에 일정 편집 및 커서 위치 공유
- **일자별 경로 최적화**: 여행 일자별로 최적화된 경로 시각화 제공
- **초대 코드 공유**: 간편한 초대 코드로 친구를 여행 계획에 초대

### 📝 생생한 후기 (Review Board)

- **멀티미디어 리뷰**: 사진과 함께 생생한 여행 후기 작성
- **좋아요 기능**: 마음에 드는 리뷰 스크랩 및 좋아요 표시
- **위치 기반 태그**: 리뷰 작성 시 방문한 관광지 태그 기능 (계획 연동)
- **갤러리 뷰**: 사진 중심의 직관적인 리뷰 목록 조회

### 💬 실시간 소통 (Live Chat)

- **여행 그룹 채팅**: 여행 계획 멤버 간의 실시간 채팅 지원
- **알림 서비스**: 새로운 메시지 및 일정 변경 사항 실시간 알림

### 👤 사용자 관리

- **보안 로그인**: JWT 기반의 안전한 인증 및 세션 관리
- **마이페이지**: 내가 쓴 리뷰, 참여 중인 여행, 찜한 여행지 관리

## 💻기술 스택

### Frontend

- **Framework**: Vue 3 (Composition API)
- **Build Tool**: Vite
- **State Management**: Pinia
- **Styling**: SCSS (Sass), CSS Modules
- **Map**: Kakao Maps API, D3.js (Geo visualizations)
- **Real-time**: Socket.io Client, StompJS

### Backend

- **Language**: Java 21
- **Framework**: Spring Boot 3.5.8
- **ORM**: MyBatis 3.0.5
- **Database**: MySQL 8.0+
- **Security**: Spring Security, JWT (Json Web Token)
- **External**: Firebase Admin SDK (Push Notifications)

### Infrastructure & Tools

- **Version Control**: Git, GitHub
- **API Test**: Postman

## 📁 폴더 구조

```
EnjoyTrip_06_YYS_HYC/
├── TripArchaive/                  # Frontend (Vue.js)
│   ├── src/
│   │   ├── assets/                # 정적 자원 (이미지, 스타일)
│   │   ├── components/            # 재사용 컴포넌트
│   │   ├── stores/                # Pinia 상태 관리
│   │   ├── views/                 # 페이지 뷰 (Attraction, Home, TripPlan 등)
│   │   └── App.vue
│   ├── index.html
│   ├── package.json
│   └── vite.config.js
│
├── TripArchiveServer/             # Backend (Spring Boot)
│   └── trip-archive/
│       ├── src/
│       │   ├── main/
│       │   │   ├── java/com/triparchive/trip_archive/
│       │   │   │   ├── config/        # 설정 파일 (Security, Web, WebSocket)
│       │   │   │   ├── controller/    # API 컨트롤러 (Auth, Trip, Review 등)
│       │   │   │   ├── dto/           # 데이터 전송 객체
│       │   │   │   ├── entity/        # DB 엔티티 (User, Trip, Review 등)
│       │   │   │   ├── service/       # 비즈니스 로직
│       │   │   │   └── mapper/        # MyBatis 매퍼 인터페이스
│       │   │   └── resources/
│       │   │       ├── mapper/        # MyBatis XML 쿼리
│       │   │       └── application.properties
│       └── build.gradle
│
├── 발표자료/                       # 프로젝트 발표용 PPT
└── 설계문서/                       # 요구사항 정의서, 유스케이스, ERD 등
```

## 🗄️ 데이터베이스 모델링 (ERD)

주요 엔티티 관계는 다음과 같습니다:

- **User**: 사용자 정보 (이메일, 닉네임, 프로필 이미지)
- **Trip**: 여행 정보 (제목, 기간, 초대코드)
- **TripMember**: 여행 참여 멤버 (M:N 관계 해소)
- **ItineraryItem**: 여행 상세 일정 (순서, 장소 정보)
- **Review**: 여행 후기 게시글
- **MapRegion**: 지역별 통계 및 메타 데이터

_(자세한 스키마 구조는 `설계문서` 디렉토리의 문서를 참조해주세요)_

## 🔧 주요 API 엔드포인트

### Auth & User (`/api/auth`, `/api/users`)

- `POST /login`: 사용자 로그인
- `POST /signup`: 회원가입
- `GET /me`: 내 정보 조회

### Trip (`/api/trips`)

- `POST /`: 여행 생성
- `GET /{tripId}`: 여행 상세 조회
- `POST /{tripId}/join`: 초대 코드로 여행 참여
- `PUT /{tripId}/itinerary`: 일정 수정 (Drag & Drop 반영)

### Chat (`/api/chat`)

- `GET /history/{roomId}`: 채팅 내역 조회
- `WS /ws-stomp`: 웹소켓 연결 엔드포인트

### Review (`/api/reviews`)

- `GET /`: 리뷰 목록 조회
- `POST /`: 리뷰 작성 (이미지 업로드 포함)
- `POST /{reviewId}/like`: 좋아요 토글

## 🛠️ 설치 및 실행 방법

### 1. Backend 설정

```bash
cd TripArchiveServer/trip-archive

# 데이터베이스 설정 (application.properties 참고)
# MySQL DB 생성 및 설정 필요

# 빌드 및 실행
./gradlew bootRun
```

### 2. Frontend 설정

```bash
cd TripArchaive

# 의존성 설치
npm install

# 개발 서버 실행
npm run dev
```

### 3. 접속

웹 브라우저에서 `http://localhost:5173` (Vite 기본 포트)으로 접속합니다.

## 📝 라이선스

이 프로젝트는 SSAFY 1학기 관통 프로젝트의 일환으로 개발되었습니다.
