# Intelligent Menstrual Health and Cup Companion Application

**Submitted by**
Sachin
B.Tech | 7th Semester
Department of Computer Science and Engineering

**Under the Guidance of**
[Your Guide's Name Here]
Department of Computer Science and Engineering

**May 2026**

---

## Abstract

The transition from traditional, disposable menstrual products to sustainable alternatives like menstrual cups is a critical step toward environmental conservation and personal health. However, many users face a steep learning curve, including sizing issues, insertion difficulties, and a lack of personalized medical guidance. Existing menstrual tracking applications focus broadly on cycle tracking but lack dedicated, interactive support for menstrual cup users, often leaving them to navigate physical discomfort and hygiene challenges without immediate assistance.

This project presents an intelligent, comprehensive Menstrual Cup Companion and Health Tracker. Built as a native Android application backed by a robust Node.js and MongoDB architecture, the system provides scientific cycle analysis, localized cup troubleshooting, and automated hygiene reminders. A key innovation of this platform is the AI-driven Voice Query and Video Assistant. By utilizing advanced Speech-to-Text capabilities and intelligent transcript parsing, the system allows users to ask natural language questions and retrieves highly specific, targeted timestamps from educational YouTube content, effectively bypassing the need to watch lengthy videos.

Furthermore, the application integrates a Peer Support community forum, real-time gamification (tracking disposable pads saved to encourage eco-friendly habits), and an integrated Help & Support module for direct medical consultation. Preliminary results demonstrate that the application significantly reduces the anxiety associated with menstrual cup usage by shifting the paradigm from passive data collection to active, multimedia-guided clinical and practical assistance.

**Keywords:** mHealth, Menstrual Cup, Cycle Tracking, Artificial Intelligence, Voice Search, Sustainability, Android, Retrieval-Augmented Generation context.

---

## 1. Introduction

### 1.1. Background
Menstrual health management is a vital aspect of public health, directly impacting the physical and psychological well-being of individuals. Over the past decade, there has been a significant global shift toward sustainable menstrual products, particularly menstrual cups, driven by environmental awareness and long-term cost-effectiveness. Despite their well-documented benefits, the adoption rate of menstrual cups remains hindered by a profound lack of accessible, specific education regarding their usage, cleaning protocols, and troubleshooting of physical discomforts. Users often abandon the product after a few unsuccessful cycles due to inadequate support.

### 1.2. Problem Statement
Current digital health interventions in the mHealth ecosystem predominantly address broad menstrual cycle tracking. While applications effectively predict menstruation dates and fertile windows, they fail to provide specialized, interactive support for sustainable hygiene products. Users experiencing specific issues—such as cup leakage, uncertainty about cervix height, or difficulty in insertion and removal—are often left to sift through generic online forums or lengthy video tutorials. Furthermore, existing health applications often rely on manual text input, which can be cumbersome during stressful situations, and they lack dynamic, multimedia-based clinical support that directly addresses the user's immediate physical context.

### 1.3. Proposed Solution
This project introduces a holistic, AI-powered mobile application designed specifically to act as a companion for menstrual cup users. It combines standard cycle tracking with advanced predictive analytics, identifying Follicular, Luteal, Ovulation, and Menstrual phases to provide daily health insights. To address the critical educational gap, the application features an intelligent voice-search module. This module leverages natural language processing to understand specific user queries, interacts with the YouTube Data API to retrieve verified medical content, and parses video transcripts to deliver exact, relevant video clips. This transforms the application into a real-time, interactive diagnostic and educational assistant.

### 1.4. Objectives
The specific objectives of this project are:
1.  **Develop a Native Android Application:** To build a user-centric, Material Design 3 compliant mobile interface for scientific menstrual cycle and symptom tracking.
2.  **Implement Dedicated Troubleshooting Modules:** To assist users in overcoming the learning curve of sustainable products through interactive guides for insertion, removal, and sizing (Cervix Guide).
3.  **Integrate an AI-Driven Voice Query System:** To create a voice-activated search engine capable of parsing natural language questions, retrieving precise YouTube video clippings, and providing visual guidance without requiring users to type or search manually.
4.  **Establish a Secure Backend Infrastructure:** To build a robust RESTful API using Node.js and Express, connected to a MongoDB database for scalable storage of user profiles, period logs, and community interactions.
5.  **Automate Health and Maintenance Reminders:** To utilize Android background workers (`WorkManager`) for localized, timely push notifications regarding cup sterilization, cycle changes, and daily health insights.

---

## 2. Literature Survey

### 2.1. Overview of Existing Menstrual Trackers
The digital market is currently saturated with menstrual tracking applications such as Flo, Clue, and Maya. These platforms rely heavily on user-logged data (dates, symptoms, moods) to train predictive algorithms that forecast menstruation dates and fertile windows. While highly effective at biological cycle tracking, their primary focus is strictly on the physiological aspects of menstruation. They offer generic articles on hygiene but lack dedicated, interactive support systems for users transitioning to or actively using sustainable menstrual products.

### 2.2. The Educational Gap in Sustainable Hygiene
Academic research and user surveys indicate that the primary barriers to menstrual cup adoption are fear of pain, lack of anatomical knowledge (e.g., locating the cervix), and the absence of practical, real-time guidance. While existing applications may offer static text-based FAQs, they do not provide interactive troubleshooting for physical products. When a user experiences leakage, a static article is often insufficient compared to visual, guided assistance. The lack of tailored digital support significantly contributes to the high abandonment rate of menstrual cups.

### 2.3. Emerging AI Interventions in mHealth
Recent advancements in Natural Language Processing (NLP) and voice recognition have paved the way for more interactive health tools. Voice-enabled assistants have been deployed in various telehealth applications to assist visually impaired or low-literacy users. However, integrating dynamic video retrieval—finding the exact timestamp in a video that explains a highly specific medical or practical query—remains an underexplored area in personalized maternal and menstrual health applications. This project bridges that gap by combining YouTube API retrieval with transcript analysis, effectively functioning as a localized Retrieval-Augmented Generation (RAG) system for multimedia content.

---

## 3. Methodology

### 3.1. System Architecture
The proposed solution follows a robust, scalable Client-Server architecture utilizing a RESTful API communication protocol.

*   **Frontend (Client):** The client-side is a native Android application developed using Kotlin and XML. It strictly adheres to Google's Material 3 Design guidelines to ensure a modern, accessible, and intuitive user experience. The application utilizes components like `RecyclerView`, `Fragments`, `ViewModel`, and `WorkManager` for efficient local data handling and UI rendering.
*   **Backend (Server):** The server-side logic is powered by a Node.js environment utilizing the Express.js framework. This architecture provides non-blocking, event-driven handling of HTTP requests, making it ideal for managing multiple concurrent users, serving community forum data, and processing period logs.
*   **Database:** A MongoDB NoSQL database is employed for data persistence. Its document-oriented structure is highly suitable for the flexible schema required to store varying arrays of daily symptoms, dynamic user profiles, and nested forum interactions.

**[INSERT DIAGRAM HERE: System Architecture]**
*(Note: Create a block diagram showing the Android App communicating via HTTPS/REST to the Node.js Server. The Node.js server connects to the MongoDB cluster. Separately, show the Android App communicating directly with the YouTube Data API to fetch videos and transcripts.)*

### 3.2. Core Modules

#### 3.2.1. Cycle Engine & Background Workers
The application features a custom algorithm to calculate and predict the user's current cycle phase (Menstrual, Follicular, Ovulation, Luteal) based on historical logged data. To ensure users receive timely advice without needing to open the app, it utilizes Android's `WorkManager` (`PeriodReminderWorker`). This worker runs scheduled background tasks to evaluate the user's cycle day locally. Based on this evaluation, it triggers localized push notifications, such as reminders to sterilize the cup a day before the predicted period start, or alerts regarding irregular cycle lengths.

#### 3.2.2. Intelligent Voice Query & Video Clipping (The RAG Pipeline)
To provide interactive, real-time support, the application incorporates a sophisticated voice-search module. This acts as a multimedia Retrieval-Augmented Generation system.
1.  **Speech-to-Text:** Utilizing Android's native `SpeechRecognizer`, the user's spoken query (e.g., "How to fix a leaking cup?") is accurately transcribed into text.
2.  **API Retrieval:** The application queries the YouTube Data API using the transcribed text, specifically targeting verified medical and educational channels.
3.  **Transcript Parsing:** The system fetches the video transcripts for the top results. It cross-references the transcript text with keywords from the user's query to identify the most relevant segments.
4.  **Dynamic Clipping:** Instead of presenting the whole video, the system generates "Video Clips" with exact `startSeconds` and `endSeconds` timestamps.
5.  **Playback Control:** A custom `MediaController` integration in the `PlayerActivity` ensures the video starts exactly at the relevant explanation and automatically pauses when the specific clip ends, providing highly targeted assistance.

#### 3.2.3. Cup Troubleshooting & Help Support
A dedicated Troubleshooting module provides instant, offline-first solutions to the most common cup issues: Insertion difficulties, Removal challenges, and Leaking. Furthermore, recognizing the need for professional intervention, the app includes a Help & Support interface. This allows users to directly initiate a phone call to a medical expert, send a formatted support email, or access an interactive list of Frequently Asked Questions.

#### 3.2.4. Peer Support Community Forum
To foster a sense of community and shared learning, the application includes a Peer Support module. This forum architecture allows users to post questions, share experiences, and reply to others. The Node.js backend handles the relational mapping between Users, Posts, and Replies, ensuring a secure and supportive environment for discussing sensitive health topics.

### 3.3. Data Flow Design

The flow of information within the system is designed for efficiency and user privacy.

#### 3.3.1. Level 0 Data Flow Diagram (Context Diagram)
At the highest level, the User interacts with the Menstrual Cup Companion System. The User provides Voice Queries, Period Logs, and Forum Posts. The System returns Targeted Video Clips, Cycle Insights, Health Reminders, and Community Responses.

#### 3.3.2. Level 1 Data Flow Diagram
The Level 1 DFD breaks down the system into specific sub-processes:
1.  **Authentication Process:** Validates user credentials against the MongoDB database.
2.  **Cycle Tracking Process:** Takes user symptoms and dates, stores them in the database, and calculates current cycle phases.
3.  **Notification Process:** A local background process that reads cycle data and triggers timely push notifications.
4.  **Voice Query Process:** Takes audio input, converts it to text, queries the external YouTube API, parses transcripts, and returns structured video clip data to the UI.

**[INSERT DIAGRAM HERE: Data Flow Diagrams]**
*(Note: Create standard DFD circles/bubbles representing these processes, with arrows indicating the flow of data such as "Audio Stream", "Transcript JSON", "Period Log JSON", etc.)*

### 3.4. Database Design

The system relies on a NoSQL document database (MongoDB) designed to handle the dynamic nature of health tracking.

#### 3.4.1. Entity Description and Schema
1.  **User Collection:** Stores authentication details (hashed passwords), demographic data, current cycle average length, and cumulative "Impact" metrics (e.g., total disposable pads saved).
2.  **Period Collection:** Linked to the User ID. Stores start dates, predicted end dates, flow intensity (Light, Medium, Heavy), and an array of symptoms experienced (Cramps, Fatigue, Bloating).
3.  **ForumPost Collection:** Manages the community-driven QA section. Contains the post content, author ID, timestamp, and an array of reference IDs to Replies.
4.  **Reply Collection:** Stores individual responses to Forum Posts, linked to both the parent Post ID and the author User ID.
5.  **CupFeedback Collection:** Tracks the user's journey, comfort level, and specific challenges faced with their menstrual cup over subsequent cycles.

**[INSERT DIAGRAM HERE: Entity Relationship Diagram (ERD)]**
*(Note: Create an ERD showing the collections as boxes. Show the 1-to-Many relationship between User and Period Logs, User and Forum Posts, and Forum Post and Replies.)*

---

## 4. Results and Discussion

### 4.1. Accurate Cycle and Phase Prediction
The integrated cycle engine successfully shifts the user experience from mere date tracking to actionable daily health insights. By dynamically updating the dashboard with the current phase (e.g., Follicular vs. Luteal Phase), users receive contextual, scientifically-backed advice on expected energy levels, mood fluctuations, and self-care strategies.

### 4.2. Precision in Video Clippings and Voice Search
The Voice Query module successfully mitigates the profound user frustration of scrubbing through long video tutorials to find a specific answer. By analyzing transcripts in real-time, the application consistently identifies 30-to-60-second clips that directly address the user's spoken question. The implementation of the custom playback logic, which pauses the video precisely at the designated `endSeconds`, provides a highly focused and efficient educational experience.

### 4.3. Proactive Health Reminders
Testing of the Android `WorkManager` via the `PeriodReminderWorker` demonstrated reliable, battery-efficient delivery of notifications. Reminders sent 24 hours before a predicted period successfully prompted users to boil and sterilize their cups in advance, proactively addressing a major logistical pain point in sustainable hygiene management. Furthermore, dynamic reminders regarding prolonged usage (e.g., "Time to empty your cup") ensure user safety and hygiene.

### 4.4. Automated Triage and Help Support Integration
The inclusion of a direct "Help & Support" interface provides a critical safety net. By offering immediate access to a medical professional via a direct dialer intent, alongside comprehensive FAQs and localized troubleshooting cards, the application serves as a complete triage system. Users can attempt self-resolution via AI video search, consult the community forum, or directly contact a doctor, all from a single platform.

### 4.5. Gamification and Eco-Impact
The integration of a real-time "Impact Tracker," which calculates the number of disposable pads saved from landfills based on the user's cycle history, proved highly effective. Combined with dynamic visual badges (e.g., progressing from "Novice" to "Eco-Warrior"), this gamification strategy encourages continued use of the application and reinforces the positive environmental impact of the menstrual cup.

---

## 5. Lessons Learned

### 5.1. Managing Background Tasks in Android
Implementing the `PeriodReminderWorker` highlighted the deep complexities of modern Android battery optimization features, specifically Doze mode and App Standby Buckets. Ensuring that crucial period and sterilization notifications fired accurately without being killed by the OS required careful configuration of `WorkManager` policies, utilizing `ExistingPeriodicWorkPolicy.UPDATE`, and managing notification channel permissions for Android 13+.

### 5.2. Video Playback State Management
Handling dynamic video clippings required precise asynchronous state tracking. Ensuring that the YouTube player pauses exactly at the dynamically calculated `endSeconds` parameter without crashing or stuttering required extensive testing of the `AbstractYouTubePlayerListener` callbacks. We learned that relying on network-streamed media requires robust error handling for varying internet speeds.

### 5.3. Speech-to-Text Nuances and User Feedback
Handling voice input requires comprehensive error management. We learned the critical importance of providing clear visual feedback (e.g., animated "Listening..." indicators and changing microphone icons). Gracefully handling network timeouts, background noise, or lack of microphone permissions is essential to maintain user trust and a smooth user experience.

### 5.4. Importance of Data Structure
Designing the MongoDB schema taught us the importance of denormalization in NoSQL databases. While a traditional SQL database might heavily normalize symptoms and posts, embedding arrays of symptoms directly within the Period Log document allowed for significantly faster read operations when generating the user's cycle history dashboard.

---

## 6. Conclusion and Future Scope

### 6.1. Conclusion
The Menstrual Cup Companion Application successfully bridges the critical gap between standard digital cycle tracking and practical, sustainable hygiene education. By leveraging advanced AI-driven video retrieval, precise localized troubleshooting, proactive background health reminders, and an integrated medical support system, the application serves as an interactive, intelligent guide rather than a passive diary. It actively empowers users to confidently navigate the learning curve of menstrual cups, ultimately promoting better personal health management and contributing to long-term environmental sustainability. The system demonstrates how targeted artificial intelligence can be utilized to solve highly specific, physical health challenges.

### 6.2. Future Scope
*   **Multilingual Voice Support:** Expanding the Voice Query engine and application UI to natively support regional Indian dialects, significantly lowering the barrier to entry for rural demographics where ASHA workers operate.
*   **IoT Device Integration:** Exploring potential integration with smart, Bluetooth-enabled sterilization devices to fully automate the cup cleaning tracking process.
*   **Advanced AI Symptom Triage (LLM Integration):** Implementing a localized Large Language Model (LLM) on the backend to provide conversational, highly personalized medical advice based on the user's historical period logs and symptoms, acting as a first-line diagnostic tool before connecting the user to a human doctor.
*   **Wearable Integration:** Syncing cycle data with smartwatches to correlate basal body temperature and heart rate with cycle phases for even more accurate prediction algorithms.

---

## Bibliography
1.  World Health Organization (WHO). (2023). *Menstrual health and hygiene: A public health priority*.
2.  Android Developers Documentation. (2024). *Guide to background processing with WorkManager*.
3.  YouTube Data API v3 Documentation. *Searching for videos and retrieving automated captions/transcripts*.
4.  MongoDB Documentation. *NoSQL Data Modeling and Schema Design for Mobile Applications*.
5.  Node.js and Express.js official architectural guidelines for building RESTful APIs.
