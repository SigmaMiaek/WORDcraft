# WORDcraft 1.7.0

## Minecraft 26.4.1 port

- Added a Fabric build for Minecraft 26.4.1 with Fabric Loader 0.20.1, Fabric API 0.170.1+26.4.1 and Java 25.
- Updated both exam interfaces, the download overlay, folder shortcuts and image and video playback for the new game APIs.
- Migrated the K and J shortcuts and ELE.10 answer keys to the new input system. Num Lock and Caps Lock can stay on during exams.
- Included the category B HTTPS compatibility fixes and detailed download reports from the Minecraft 1.21.1 edition.

## Study modes

- Choose between category B driving theory and ELE.10 renewable energy theory in the WORDcraft menu.
- Practise offline with 160 original Polish ELE.10 questions and explanations across seven curriculum units. The exercise set is independent of the official CKE exam papers.
- Take a 40-question, 60-minute written mock exam. Each task has four options and one correct answer. A score of 20 out of 40 passes the written mock exam.
- Change or clear answers, flag tasks, jump to any question and find the first unanswered task before handing in the test.
- Use A–D or 1–4 to select an answer and the left and right arrow keys to navigate the exam.
- Filter practice by topic, use manual questions or automatic three-question sessions, and review mistakes after each attempt.
- Keep exam history, mistakes and review lists separate for each subject. Existing category B progress stays in its original file.

# WORDcraft 1.6.0

- Answers can now be selected and submitted before or during video playback in practice and exam modes, allowing users to continue without watching the entire video.
- Failed media downloads now trigger a random replacement question. Exam replacements preserve the question type and point value without counting the failed download as an incorrect answer.
- Added bounded recovery attempts, avoiding previously failed media and falling back to cached content or questions without media.
- Added an experimental background download option for all learning images and videos, allowing users to keep playing while downloading.
- Added calculated disk-space warnings, estimated download and temporary-file sizes, and available-space checks before bulk downloading.
- Added buttons to open the local media folder directly from the settings and download screens.
- Added pause and resume controls. Bulk downloads reuse verified local files and support resuming partial downloads.
- Bulk downloading now automatically pauses after three consecutive failures and when importing or refreshing the question bank.
- Added an in-game download overlay in the lower-left area, showing file counts, completed and total media size, a progress bar, transfer speed in MB/s, and estimated time remaining.
- Download counters and progress now refresh once per second. Transfer speed and ETA are smoothed to reduce visual jumps, while pause and completion updates remain immediate.
- Background downloads stop cleanly when Minecraft closes; downloaded files remain available for the next session.
- Added a custom project icon.
- Reduced the JAR size through stronger lossless compression while retaining Linux, Windows, and macOS support.

Requirements: Minecraft 26.2, Fabric, and Java 25 or later.
