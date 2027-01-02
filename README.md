# momy is here

แอปเกมลากเส้นหาแม่สำหรับ Android tablet มี 15 ด่าน สร้างแยกจากแอปน้องหยด ต่อท่อ โดยใช้ application ID `com.example.momyishere` และเก็บข้อมูลในพื้นที่ของแอปใหม่ ไม่ย้ายดาวจากแอปเดิมโดยอัตโนมัติ

## Build

ใช้ JDK 17 และ Android SDK platform 35 แล้วรัน:

```sh
./gradlew testDebugUnitTest lintDebug
./gradlew assembleDebug
```

ไฟล์ debug APK อยู่ที่ `app/build/outputs/apk/debug/app-debug.apk` ต้องทดสอบการติดตั้ง การลาก การเล่นเสียง และการบันทึกบนแท็บเล็ตหรืออีมูเลเตอร์ก่อนใช้งานจริง

## Assumptions

- ชื่อแอปสะกด `momy is here` ตามที่ผู้ใช้ระบุ
- แอปใหม่เปิดเฉพาะเกมลากเส้น แอปต่อท่อเดิมและข้อมูลของแอปเดิมไม่ได้ถูกแก้ไข
- คะแนนและการตั้งค่าในแอปใหม่นี้เริ่มต้นใหม่ เพราะ Android แยกข้อมูลของแต่ละแอป

- เวอร์ชัน 1.2 ให้ตัวละครสไตล์ Godzilla กลายเป็นเด็กเดินจูงมือแม่กลับบ้าน
- ด่าน 1–15 ปรับเส้นให้ยาวขึ้นตามลำดับและมีทางโค้งมากขึ้น โดยคงความกว้างของพื้นที่ลากและไม่มีการหักดาว
- ดาวและการตั้งค่าเดิมยังใช้ storage key เดิมเมื่อติดตั้งทับด้วยคีย์เซ็นเดิม

## อัปเดต UI / เสียง / ระดับความยาก
- ตัวละครเป็นไดโนเสาร์มอนสเตอร์วาดด้วยโค้ด เมื่อผ่านด่านจะกลายเป็นเด็กเดินจูงมือแม่กลับบ้าน
- เสียงเพลงพื้นหลังวนต่อเนื่องและเสียงเอฟเฟกต์ สร้างจากโค้ด (`audio/Synth.kt`) ไม่มีไฟล์เสียง; เปิด/ปิดด้วยปุ่มเสียงเดิม
- ระดับความยาก: ง่าย / กลาง / มือนิ่ง (ความกว้างทางเดินที่ยอมให้ 46 / 36 / 28 dp) เลือกที่หน้าเลือกด่าน บันทึกคีย์ `trace_difficulty`
- ยังคงไม่มีจับเวลา ไม่หักดาว
- สถานะการตรวจ: เทสต์โดเมน+เสียง 87 ข้อผ่านด้วย kotlinc; โค้ด Compose ยังไม่เคย build/lint/รันบนอุปกรณ์


## เวอร์ชัน 2: ฝึกเขียนตัวอักษร A–Z
- เกมเปลี่ยนเป็นฝึกลากเส้นประตามตัวพิมพ์ใหญ่ A–Z (26 ตัว) ทีละเส้นตามลำดับการเขียน
- เขียนไม่พลาดเลย: มอนสเตอร์เดินไปพ่นไฟทำลายตึก และได้ 1 ดาว
- ออกนอกเส้น (นับเป็นพลาด): เขียนจนจบได้ แต่มอนสเตอร์จะเดินมาแล้วเดินกลับ ไม่ได้ดาว และตัวอักษรเริ่มใหม่ให้ลองอีกครั้ง
- แก้ปัญหาปากกาลากไม่ได้: เลิกบังคับให้เป็นชนิด stylus แล้ว รับได้ทั้งนิ้ว ปากกา และปากกาที่ระบบรายงานเป็นนิ้ว
- ใช้คีย์เก็บข้อมูลใหม่ `letter_*` ดาวจากเวอร์ชันเก่า (15 ด่าน) จึงไม่ถูกนับ
- เทสต์โดเมน+เสียง 67 ข้อผ่านด้วย kotlinc (เฉพาะชุดที่รันได้ในเครื่องผม) ส่วนหน้าจอ Compose ยังไม่ได้ build/lint/ทดสอบบนแท็บเล็ต
- ตัวมอนสเตอร์ใช้ภาพที่ผู้ใช้ออกแบบเอง (res/drawable-nodpi/monster.png) พร้อมเอฟเฟกต์ไฟ; ภาพเก่าที่วาดด้วยโค้ดเป็น fallback

## Version 3 notes
- Lowercase a–z added (52 levels), the letter is read aloud on a clean trace.
- Sounds: louder music, Fire, Collapse, Warn and one attack sound per monster (Wind, Fireball, Crystal, Boulder, Beam, Thunder, Meteor).
- 8 monsters (`ui/art/Roster.kt`). Clean letters in a row bring helpers: streak 2 = +1, streak 3+ = +2 (max 3 attackers).
  Each has its own movement (`ui/screens/TraceStage.kt`) and attack effect (`ui/art/Attacks.kt`). Bird and Dragon flap wings.
- Streak is kept in memory (`AppViewModel.traceStreak`); a mistaken letter resets it.
- Not yet compiled with Gradle: run `./gradlew testDebugUnitTest assembleDebug` and check on the tablet.

## Version 4 notes: word practice (ฝึกเขียนคำศัพท์)
- 152 English words for Thai Prathom 3, in 8 themes (`domain/tracing/Words.kt`). Source of the list: the grade 3 list (154 words) in
  https://www.mdh.go.th/news_file/p75850761016.pdf. Left out: "gun" (weapon) and "living-room" (hyphen). Theme grouping and Thai glosses are ours.
- A word is played by the same tracing screen as a letter: all its letters' strokes in order (up to 6 letters on one row, longer words on two rows).
  Clean trace = star, the word is read aloud, the monster (and streak helpers) wreck the building; the building size follows the word length.
- Progress is stored under its own key `word_completed`; the letter games' keys are untouched. The difficulty setting is shared with letters.
- Not yet compiled with Gradle or tried on a device: run `./gradlew testDebugUnitTest assembleDebug`.

## Version 5 notes: hero Nava, chapters and mystery fruit
- Lead character is now the hero "นาวา" (sword slash, blue/teal effect, `Slash` sound). Letters always use the hero.
- Word practice has two random-chapter buttons (this theme / all themes): 5 different words per chapter, shuffled each time; recent chapters' words are avoided (`WordRounds`).
- All 5 words clean in a chapter -> mystery fruit -> slot-machine reveal -> the hero turns into a random monster (rarer kinds less likely, `rarityWeight`) for the next chapter. Any mistake -> round-end screen, no fruit.
- Unlocked forms are saved (`forms_unlocked`); "reset progress" clears them.

## ฝึกเขียนตัวเลข 1–20

เลือก “ตัวเลข 1–20” จากหน้าแรก เด็กเลือกเลขที่ต้องการ ลากตามเส้นทีละหลัก และแตะปุ่มลำโพงเพื่อฟังชื่อเลขภาษาไทยซ้ำได้ การอ่านใช้เสียงภาษาไทยของอุปกรณ์ หากไม่มีเสียงไทย หน้ารายการเลขจะแสดงทางไปตั้งค่าเสียง ความคืบหน้าเก็บแยกในเครื่องผ่าน DataStore (`number_completed`) การล้างความคืบหน้าทั้งหมดจะล้างหมวดนี้ด้วย

### Online completion results
The web game now records optional nickname/time results through a dedicated Supabase Edge Function. Gameplay progress remains local. See `web/backend/README.md` for timing rules, staging/production isolation, verification and disable instructions. The results page is `rankings.html` and the original QR URL remains valid. Server credentials are never embedded in the browser.
