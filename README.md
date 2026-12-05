<div align="center">

# 🐢 Towinly

### It takes two To Win.

Youngers who help, elders who get help, and both win.

**[🚀 Try the live demo →](https://www.towinly.com)** · **[🎥 Watch the video →](https://lnkd.in/p/gWXjNXcX)**

[Instagram @towinly.trust](https://www.instagram.com/towinly.trust/) · [LinkedIn](https://www.linkedin.com/company/towinly/) · [Investor deck](https://github.com/Harsha-anbu-g/Towinly-App/blob/main/docs/pitch/Towinly-Investor-Deck.pdf)

*No signup needed: open the sign-in page and click **Try as an Elder** or **Try as a Helper**.*

</div>

---

## 🤝 What is Towinly?

Towinly brings together **two kinds of people**, and you pick which one you are when you create your account:

- **Elder**: an older person looking for friendship, company, or help with daily tasks.
- **Helper**: a younger person who gives time, company, and a hand with everyday things.

### Help is hard to find alone

Small daily things, like shopping, a ride, or someone to talk to, take energy that elders don't always have. On Towinly, an elder simply asks. Helpers nearby see the request and come to help with whatever is needed.

### Trust is earned, not given

Letting someone new into your life is a big step. So every member has a **Trust Score**, built from three things:

- **Profile**: a full profile with ID, phone, and photo, all checked.
- **Rooting (Trust Ladder)**: points earned each time a friendship takes a step forward.
- **Review**: star ratings from the people they have already helped.

*Elders see a helper's Trust Score before they ever say yes.*

### How trust grows: the Trust Ladder

Like a tree growing roots, every friendship on Towinly grows slowly, through **7 simple stages**:

> **Just Connected → Messaging → Phone Ready → Video Ready → Verified → Ready to Meet → Fully Trusted**

**Both people must agree to every step.** Nothing personal, like a phone number, is shared until trust has grown.

### Both sides win

> Elders have **time and money**, but need energy and company.
> Helpers have **energy and time**, but need money and care.
> **Towinly is where they meet and share, and both win.**

---

## 📸 A look inside

<table>
  <tr>
    <td align="center" width="50%"><b>Elder Dashboard</b></td>
    <td align="center" width="50%"><b>Helper Dashboard</b></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/elder-dashboard.png" alt="Elder dashboard" /></td>
    <td><img src="docs/screenshots/helper-dashboard.png" alt="Helper dashboard" /></td>
  </tr>
  <tr>
    <td align="center"><b>Trust Score</b></td>
    <td align="center"><b>Messaging</b></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/trust.png" alt="Trust score breakdown" /></td>
    <td><img src="docs/screenshots/messages.png" alt="Trust-gated messaging" /></td>
  </tr>
  <tr>
    <td align="center"><b>Profile & AWS S3 Photo Upload</b></td>
    <td align="center"><b>Admin Panel</b></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/aws.png" alt="Profile page with AWS S3 photo upload" /></td>
    <td><img src="docs/screenshots/admin.png" alt="Admin moderation panel" /></td>
  </tr>
  <tr>
    <td align="center"><b>Daily Streak</b></td>
    <td align="center"><b>How It Works</b></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/Streak.png" alt="Daily check-in streak" /></td>
    <td><img src="docs/screenshots/how-it-works.png" alt="How Towinly works guide" /></td>
  </tr>
</table>

---

## ✨ What you can do

- 🤝 **Build trust gradually**: connections move through levels (message → phone → meet), and **both people** confirm each step.
- 📝 **Post & answer needs**: elders post tasks, helpers apply, accepting one starts a connection.
- 💬 **Message privately**: chat opens once you connect; phone numbers stay hidden until trust is earned.
- ⭐ **Earn a trust score**: verification, trust-ladder progress, and reviews build your score, one connection at a time. A friendship starts to count once the elder ends a help between the two.
- 🔥 **Keep a streak**: daily elder check-ins.
- 🚨 **Stay safe**: emergency contacts, SOS, reviews, and reports.
- 👀 **Try it instantly**: one-click guest mode for beta testers.
- 👨‍👩‍👧 **Bring family in**: family members join with their own role, see the friendships an elder chooses to share, and can act for a parent when the elder allows it.
- 💌 **Pass things on**: an elder writes stories and letters and keeps private ones in an encrypted sealed box.
- 🔔 **Get push notifications**: new messages and help activity reach your phone.
- 🚫 **Block someone**: a block hides both people from each other in connections, discovery, needs, and messages.
- 👋 **Make friends like you**: elders can befriend other elders and helpers other helpers. These friendships just chat: no trust ladder, no points, no reviews, no phone numbers.
- 🫂 **See who you both know**: every Add Friends suggestion names the family members and friends you share, or the friend you are linked through.
- 🔁 **Retry safely**: every write carries an idempotency key, so a message sent on a weak signal is never saved twice.
- 🎓 **Hold a reunion**: an elder wishes to meet old classmates again and picks who plans it, a fully trusted helper or a family member. Seven steps run from the wish to the send-off. The elder approves the guest list and the plan, and the reunion closes only when every guest who came is home.
- 🐢 **Ask AI**: a help assistant answers from the user guide and looks up your own friendships, help requests and family. It can propose a daily check-in or a help request, and it posts nothing until you say yes.
- 📣 **Know who an SOS reached**: the screen says whether the alert reached all emergency contacts, some of them, family only, or no one. Each family member who can see the alert gets a ping.
- 🧭 **See who is nearest first**: discovery and browse list people and requests by distance, with a lift for a good text match.
- 🌍 **Read it in three languages**: English, French and Tamil.
- 📱 **Use the iOS app**: the [Towinly iOS app](https://github.com/Harsha-anbu-g/Towinly-App) runs on this backend and is in TestFlight.

---

## 🛠 Tech stack

| Area | Stack |
|---|---|
| **Frontend** | React 19 · Vite 8 · React Router 7 · Tailwind CSS 4 · TanStack Query · Axios · Radix UI · Framer Motion |
| **Mobile (iOS)** | React Native 0.81 · Expo SDK 54 · expo-router · TanStack Query · EAS Build · TestFlight |
| **Backend** | Java 21 · Spring Boot 3.5 · REST API · Spring MVC · Lombok · Bean Validation |
| **Security & Auth** | Spring Security · OAuth 2.0 (Google) · JWT · BCrypt · RBAC · rate limiting · CORS / CSP |
| **Database & ORM** | PostgreSQL · pgvector · Spring Data JPA / Hibernate · Flyway · connection pooling |
| **Real-time** | Spring WebSocket · STOMP · SockJS |
| **Cloud & Storage** | AWS S3 |
| **Async & Caching** | Apache Kafka · Redis · Caffeine |
| **AI** | OpenAI Chat Completions (`gpt-6-luna`) with tool calling · `text-embedding-3-small` embeddings · retrieval over the user guide in pgvector |
| **Integrations** | Brevo (email) · Twilio (SMS) · Expo push notifications · PostHog (analytics) |
| **DevOps & CI/CD** | Docker · Docker Compose · Maven · GitHub Actions · Vercel · Railway |
| **Testing & Quality** | JUnit 5 · Mockito · Vitest · Testing Library · SonarQube and Snyk on every push to `main` |

### By the numbers

| Measure | Count |
|---|---|
| Commits on `main` | 948 |
| REST endpoints | 144, across 23 controllers |
| JPA entities | 28 |
| Flyway migrations | 65 |
| Backend tests (JUnit 5 and Mockito) | 1,225, in 132 test classes |
| Frontend test files | 59 |
| User-guide passages Ask AI retrieves from | 201 |
| Ask AI eval cases | 45 |

*Source: the `main` branch on 4 December 2026. Test figures count the test cases in the code.*

> **Architecture note for reviewers:** AWS S3, Twilio, Redis, and Kafka are all fully integrated in code. Redis and Kafka are gated behind `app.redis.enabled` / `app.kafka.enabled` so the app runs the complete stack locally (via Docker Compose) but uses an in-memory cache and in-process events in production. That keeps the live demo free to host without removing the integrations.

---

## 📁 Project structure

```
Towinly/
├── backend/      Spring Boot API (auth, trust, needs, messaging, family, pass-on, reunion, assistant…)
├── frontend/     React + Vite SPA
├── docs/         Deployment runbook, operations notes, screenshots, architecture diagrams
├── .github/      CI, Snyk and SonarQube workflows
└── docker-compose.yml
```

---

## 🗺 Architecture

Every diagram below is generated from the **real Towinly code**: controllers, entities, enums, and deploy setup. Prefer to explore hands-on? **[Open the live architecture viewer →](https://harshavardhanag.com/architecture.html)**: scroll to zoom, drag to pan. The full set (14 diagrams, plus editable sources) lives in **[docs/diagrams/](docs/diagrams/)**. Click any image to open it full-size.

### The big picture

How the pieces fit together: the Vercel frontend, the Railway backend, PostgreSQL, AWS S3, Brevo email, and Google OAuth.

![C4 context diagram](docs/diagrams/architecture/08-c4-big-picture.png)

### Data model

The core tables (User, Need, Connection, Message, Trust) and how they relate.

![Entity-relationship diagram](docs/diagrams/architecture/04-er-database.png)

### Request flows

How a request travels: React page → Axios → JWT filter → controller slice → PostgreSQL.

![Request flowchart](docs/diagrams/architecture/01-flowchart.png)

Logging in: `POST /api/auth/login`, step by step.

![Login sequence diagram](docs/diagrams/architecture/02-sequence-login.png)

Applying to a need: an elder posts, a helper applies, accepting one starts a connection.

![Apply-to-need sequence diagram](docs/diagrams/architecture/03-sequence-apply-need.png)

### Code maps

Every class in the backend, grouped by slice: auth, trust, needs, messaging, and more.

![Backend code map](docs/diagrams/architecture/11-backend-code.png)

Every module in the frontend: pages, components, context, and hooks.

![Frontend code map](docs/diagrams/architecture/13-frontend-code.png)

---

## 🧠 How the trust score works

Trust is scored **per connection**. Every active friendship is worth up to **15 points**, and your total score is the sum across all of them, so trust grows with real relationships, not one-off form-filling.

| Factor | Points |
|---|---|
| **Rooting**: each stage you climb on the Trust Ladder with that person | +1 per stage *(max +7)* |
| **Review**: stars from that person's latest review of you | +1 per star *(max +5)* |
| **Profile**: how complete your own profile is | *(max +3)* |

Your profile (photo, bio, occupation, interests, social link, plus phone & ID verification) is split into **3 groups**; each fully-filled group is worth +1 and is counted toward *every* connection. An elder's profile is two groups, and the third point comes from having a family member linked.

A friendship starts to count once the elder has ended a help between the two people. Its ladder points come from the stage the pair had reached at that moment. Before the first finished help, the friendship adds nothing.

As your total grows, you move up tiers:

| Score | Tier |
|---|---|
| 90+ | Community Champion |
| 45+ | Highly Trusted |
| 15+ | Reliable |
| 1+ | Getting Started |
| 0 | New Member |

**Roles:** `ELDER` · `HELPER` · `FAMILY` · `ADMIN` *(a `BOTH` role is reserved for a future feature)*

---

## 🔒 Security

Towinly was reviewed against the **OWASP Top 10 (2021)** and scanned with **SonarQube** (SAST), **Snyk** (SCA + SAST), and **npm audit**. Highlights:

- **Access control**: identity is always derived from the verified JWT (never the request body); resource ownership is re-checked in the service layer (IDOR defense), and a per-request `isActive` check revokes suspended accounts instantly.
- **Auth & abuse limits**: OAuth 2.0 social login (Google), BCrypt password hashing, brute-force lockouts on login and OTP, IP rate limits on registration, and a per-user limiter on paid SMS sends to stop cost abuse.
- **Injection & XSS**: 100% parameterized JPA queries, React auto-escaping, and a strict Content-Security-Policy; no `dangerouslySetInnerHTML` or `eval` anywhere.
- **Hardening**: stateless sessions, an env-driven CORS allowlist (no `*`, applied to HTTP **and** WebSocket origins), security headers (`X-Frame-Options`, `nosniff`, `Referrer-Policy`, CSP), generic error responses that never leak internals, and server-validated uploads with a server-set content-type.
- **Blocks and privacy**: the server enforces blocks in both directions, stores every location snapped to a 2 km grid, shares a phone number only on an accepted connection, and never tells a stranger at sign-up whether an email already has an account.
- **Sealed letters**: the sealed box encrypts its contents with AES-GCM.
- **Idempotent writes**: an `Idempotency-Key` header makes every signed-in POST, PUT, PATCH and DELETE safe to retry. The first successful answer is stored for 24 hours per user and replayed to a retry, and Postgres advisory locks close the check-then-insert races a key cannot (two taps from two devices).
- **Ask AI guardrails**: the server strips phone numbers, email addresses and long digit runs from a question before it leaves for the model. It replaces any reply that asks for a secret, tells someone to send money, leaks a prompt section or invents a contact detail. The assistant can only propose a check-in or a help request: the server whitelists, sanitizes and caps the arguments, and the person confirms. Per-minute and per-hour limits and a daily ceiling on calls and tokens cap the spend. The eval set holds 45 cases, red-team prompts included.
- **Scans on every push**: Snyk and SonarQube run in GitHub Actions on every push and pull request to `main`.
- **Dependencies (OWASP A06)**: Snyk's dependency scanner surfaced **90 vulnerable paths** in the backend (6 critical, 46 high) that SonarQube and `npm audit` had missed, mostly transitive CVEs in Spring's bundled Tomcat/Netty, the AWS SDK, and Twilio. Remediated by upgrading **Spring Boot 3.4 → 3.5.15**, **AWS SDK S3 → 2.39.6**, and **Twilio → 10.9.2** (all backward-compatible release lines), plus a `form-data` CRLF-injection override that `npm audit` had missed → **0 vulnerable paths**, all 54 backend tests still passing.

---

## 📚 More docs

- **[Deployment runbook](docs/DEPLOYMENT.md)**: hosting, env vars, dump/restore, recovery
- **[Business pitch](docs/Towinly-Business-Pitch.docx)** · **[Technical doc](docs/Towinly-Technical-Documentation.docx)**

<div align="center">
<br>
Built with care for older adults and the people who help them. 🐢
</div>
