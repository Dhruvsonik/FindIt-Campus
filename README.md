# FindIt Campus 🎓

**A campus-based Lost and Found Management Application built with Kotlin, Jetpack Compose, and Firebase.**

FindIt Campus is an Android application designed to simplify the process of reporting, discovering, and recovering lost belongings within colleges and universities. It provides a centralized platform where students and staff can report lost or found items, communicate through real-time chat, submit ownership claims, and discover potential matches.

## ✨ Features

- **Authentication and Roles:** User authentication with student and staff roles.
- **Multi-College Support:** College-specific data separation for independent campus communities.
- **Lost and Found Listings:** Create and browse lost and found item reports.
- **Image Uploads:** Upload item images using Cloudinary.
- **AI-Assisted Matching:** Identify potential matches using item details and matching criteria.
- **Claim Management:** Submit ownership claims with approval decisions from both the claimant and finder.
- **Real-Time Chat:** Communicate with other users through claim-related conversations.
- **Read Receipts:** Track message read status.
- **Staff Dashboard:** Campus staff can monitor claims and assist with collection management.
- **Cloud Database:** Firebase Firestore provides shared, synchronized application data.
- **Local Storage:** Room database supports local data persistence.

## 🛠️ Tech Stack

| Technology | Purpose |
|---|---|
| Kotlin | Application development |
| Jetpack Compose | Modern declarative UI |
| Material 3 | UI components and styling |
| Firebase Authentication | User authentication |
| Cloud Firestore | Cloud database |
| Room | Local database |
| Cloudinary | Image storage and uploads |
| Kotlin Coroutines | Asynchronous operations |

## 📱 Application Workflow

1. Users sign in and access their college community.
2. Students report lost or found belongings.
3. Other users browse listings and explore potential matches.
4. Interested users submit ownership claims.
5. The claimant and finder independently approve or reject the claim.
6. Once both approve, the item is marked as resolved.
7. Users communicate through the claim chat to coordinate recovery.
8. Staff can monitor claims and mark approved items as collected.

## 🧠 Matching System

The application includes a rule-based matching mechanism that evaluates item details to suggest possible matches.

Current matching criteria include:

- Category match: +3 points
- Location match: +2 points

The resulting score helps identify potentially related lost and found reports. This is a rule-based matching system, not a trained machine learning model.

## 🏗️ Architecture

The application separates responsibilities across:

- **UI Layer:** Jetpack Compose screens and user interactions.
- **Data Models:** Models representing users, reports, claims, conversations, and messages.
- **Repository Layer:** Authentication, database operations, chat, claims, and matching logic.
- **Remote Services:** Firebase and Cloudinary integrations.
- **Local Persistence:** Room database components.

## ⚙️ Setup Instructions

### Prerequisites

- Android Studio
- JDK compatible with the project's Gradle configuration
- Android SDK
- A Firebase project
- A Cloudinary account

### 1. Clone the repository

```bash
git clone https://github.com/Dhruvsonik/FindIt-Campus.git
```

### 2. Open the project

Open the cloned `FindIt-Campus` directory in Android Studio and allow Gradle synchronization to finish.

### 3. Configure Firebase

1. Create a Firebase project.
2. Register an Android application using the package name:

   `com.example.finditcampus`

3. Enable Firebase Authentication and configure the authentication provider required by the app.
4. Create a Cloud Firestore database.
5. Download your Firebase `google-services.json` file.
6. Place it inside the `app/` directory.

**Note:** The Firebase configuration file is intentionally excluded from this repository. Use your own Firebase project configuration.

### 4. Configure Cloudinary

Configure your own Cloudinary account credentials using the configuration expected by the project's uploader implementation. Do not commit API secrets or private credentials.

### 5. Run the application

Connect an Android device or start an emulator, then build and run the application using Android Studio.

## 🔐 Security Notes

- Firebase configuration files and local environment files are excluded from version control.
- Firestore security rules should be deployed to the Firebase project before testing with real users.
- Never commit service-account credentials, private API secrets, signing keys, or production user data.
- Configure appropriate Firebase API restrictions and authentication controls.

## 🚧 Future Improvements

- More advanced image-based item matching.
- Push notifications for new matches and claim updates.
- Improved search and filtering.
- Analytics dashboard for campus administrators.
- Additional moderation and reporting tools.

## 👨‍💻 Developer

**Dhruvsonik**

GitHub: [@Dhruvsonik](https://github.com/Dhruvsonik)

---

*Built to make recovering lost belongings across campus easier, faster, and more organized.*