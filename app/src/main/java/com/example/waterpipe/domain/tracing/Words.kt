package com.example.waterpipe.domain.tracing

/**
 * Word writing practice: English words for Thai Prathom 3 (grade 3).
 * Source of the list: the 154-word grade 3 list in the Thai Ministry of Public Health vocabulary guide
 * (https://www.mdh.go.th/news_file/p75850761016.pdf). Two entries were left out: "gun" (a weapon, not wanted in a children's
 * game) and "living-room" (a hyphenated compound the stroke font cannot draw). The theme grouping and Thai glosses are ours.
 */
class Word(val id: Int, val text: String, val thai: String, val theme: Int)

class WordTheme(val name: String, val words: List<Pair<String, String>>)

object WordBank {
    val themes: List<WordTheme> = listOf(
        WordTheme("คนและครอบครัว", listOf(
            "daughter" to "ลูกสาว", "son" to "ลูกชาย", "grandfather" to "ตา / ปู่", "grandmother" to "ยาย / ย่า",
            "doctor" to "หมอ", "nurse" to "พยาบาล", "postman" to "บุรุษไปรษณีย์", "musician" to "นักดนตรี", "soldier" to "ทหาร",
        )),
        WordTheme("บ้านและโรงเรียน", listOf(
            "classroom" to "ห้องเรียน", "blackboard" to "กระดานดำ", "chalk" to "ชอล์ก", "sharpener" to "ที่เหลาดินสอ",
            "bookcase" to "ตู้หนังสือ", "computer" to "คอมพิวเตอร์", "homework" to "การบ้าน", "math" to "คณิตศาสตร์",
            "art" to "ศิลปะ", "English" to "ภาษาอังกฤษ", "bathroom" to "ห้องน้ำ", "bedroom" to "ห้องนอน",
            "sofa" to "โซฟา", "mirror" to "กระจก", "telephone" to "โทรศัพท์", "basket" to "ตะกร้า", "photo" to "รูปถ่าย",
        )),
        WordTheme("สัตว์", listOf(
            "duck" to "เป็ด", "goose" to "ห่าน", "goldfish" to "ปลาทอง", "hippo" to "ฮิปโป", "horse" to "ม้า",
            "kitten" to "ลูกแมว", "ox" to "วัว", "parrot" to "นกแก้ว", "penguin" to "เพนกวิน", "seal" to "แมวน้ำ",
            "snail" to "หอยทาก", "tiger" to "เสือ", "tortoise" to "เต่าบก", "turtle" to "เต่า", "wolf" to "หมาป่า",
            "bug" to "แมลง", "nest" to "รัง", "wing" to "ปีก",
        )),
        WordTheme("อาหารและเครื่องดื่ม", listOf(
            "beef" to "เนื้อวัว", "pork" to "เนื้อหมู", "meat" to "เนื้อ", "sausage" to "ไส้กรอก", "noodle" to "เส้นก๋วยเตี๋ยว",
            "pizza" to "พิซซ่า", "pie" to "พาย", "soup" to "ซุป", "salt" to "เกลือ", "sauce" to "ซอส", "honey" to "น้ำผึ้ง",
            "sweet" to "หวาน", "breakfast" to "อาหารเช้า", "lunch" to "อาหารกลางวัน", "dinner" to "อาหารเย็น",
            "coffee" to "กาแฟ", "juice" to "น้ำผลไม้", "drink" to "ดื่ม", "cabbage" to "กะหล่ำปลี", "carrot" to "แครอท",
            "cucumber" to "แตงกวา", "potato" to "มันฝรั่ง", "durian" to "ทุเรียน", "pomelo" to "ส้มโอ",
        )),
        WordTheme("ร่างกายและเสื้อผ้า", listOf(
            "body" to "ร่างกาย", "finger" to "นิ้วมือ", "neck" to "คอ", "shoulder" to "ไหล่", "jacket" to "แจ็กเก็ต",
            "jeans" to "กางเกงยีนส์", "shorts" to "กางเกงขาสั้น", "shampoo" to "แชมพู", "soap" to "สบู่",
            "toothbrush" to "แปรงสีฟัน", "toothpaste" to "ยาสีฟัน",
        )),
        WordTheme("ของใช้และของเล่น", listOf(
            "bell" to "กระดิ่ง", "drum" to "กลอง", "guitar" to "กีตาร์", "piano" to "เปียโน", "violin" to "ไวโอลิน",
            "bicycle" to "จักรยาน", "bike" to "จักรยาน", "truck" to "รถบรรทุก", "airplane" to "เครื่องบิน", "castle" to "ปราสาท",
            "flag" to "ธง", "ink" to "หมึก", "lock" to "กุญแจ", "log" to "ท่อนไม้", "mop" to "ไม้ถูพื้น", "plastic" to "พลาสติก",
            "stick" to "ไม้", "wood" to "ไม้ (เนื้อไม้)", "dice" to "ลูกเต๋า", "golf" to "กอล์ฟ", "skate" to "เล่นสเก็ต",
            "slide" to "สไลเดอร์", "swing" to "ชิงช้า", "hut" to "กระท่อม",
        )),
        WordTheme("คำกริยา", listOf(
            "act" to "แสดง", "borrow" to "ยืม", "buy" to "ซื้อ", "change" to "เปลี่ยน", "eat" to "กิน", "give" to "ให้",
            "hit" to "ตี", "hold" to "ถือ", "hop" to "กระโดดขาเดียว", "join" to "เข้าร่วม", "keep" to "เก็บ", "move" to "เคลื่อนที่",
            "read" to "อ่าน", "reach" to "เอื้อมถึง", "sleep" to "นอน", "smile" to "ยิ้ม", "speak" to "พูด", "study" to "เรียน",
            "use" to "ใช้", "want" to "ต้องการ", "wash" to "ล้าง", "watch" to "ดู", "write" to "เขียน", "fishing" to "ตกปลา",
        )),
        WordTheme("บรรยายและสถานที่", listOf(
            "air" to "อากาศ", "around" to "รอบ ๆ", "beautiful" to "สวยงาม", "bottom" to "ด้านล่าง", "chance" to "โอกาส",
            "correct" to "ถูกต้อง", "cross" to "ข้าม", "dirty" to "สกปรก", "double" to "สองเท่า", "false" to "ผิด / เท็จ",
            "true" to "จริง", "wrong" to "ผิด", "great" to "ยอดเยี่ยม", "noon" to "เที่ยงวัน", "month" to "เดือน", "pair" to "คู่",
            "path" to "ทางเดิน", "question" to "คำถาม", "rainy" to "ฝนตก", "river" to "แม่น้ำ", "sand" to "ทราย",
            "grass" to "หญ้า", "garden" to "สวน", "thirsty" to "หิวน้ำ", "blank" to "ว่างเปล่า",
        )),
    )

    val all: List<Word> = themes.flatMapIndexed { ti, t -> t.words.map { ti to it } }
        .mapIndexed { i, (ti, w) -> Word(i + 1, w.first, w.second, ti) }

    val count: Int get() = all.size
    fun byId(id: Int): Word = all[(id - 1).coerceIn(0, all.size - 1)]
    fun inTheme(theme: Int): List<Word> = all.filter { it.theme == theme }
}

/** Writing area for words on the 1280x800 canvas (the building stands to the right of it). */
object WordBox {
    const val X = 120f
    const val Y = 160f
    const val W = 760f
    const val H = 490f
    private const val GAP = 16f
    private const val CAP_HEIGHT = 0.78f   // capitals sit on the lowercase baseline (y = 0.78 in the unit box)

    /** One row up to 6 letters; longer words go on two rows. */
    fun rowsFor(n: Int) = if (n <= 6) 1 else 2

    /** Builds the strokes of [text]: letters left to right, row by row, each letter's strokes in writing order. */
    fun strokes(text: String, idBase: Int): List<TraceLevel> {
        val rows = rowsFor(text.length)
        val perRow = (text.length + rows - 1) / rows
        val targetH = if (rows == 1) 300f else 190f
        val slot = W / perRow
        val bw = minOf(slot - GAP, 0.66f * targetH)
        val h = minOf(targetH, bw / 0.5f)
        val rowW = perRow * (bw + GAP) - GAP
        val totalH = rows * h + (rows - 1) * 40f
        val top = Y + (H - totalH) / 2f
        val out = ArrayList<TraceLevel>()
        text.forEachIndexed { i, ch ->
            val row = i / perRow
            val col = i % perRow
            val inRow = minOf(perRow, text.length - row * perRow)
            val thisRowW = inRow * (bw + GAP) - GAP
            val x0 = X + (W - thisRowW) / 2f + col * (bw + GAP)
            val y0 = top + row * (h + 40f)
            val yScale = if (ch.isUpperCase()) CAP_HEIGHT else 1f
            for ((k, s) in (Letters.glyph(ch) ?: error("no glyph for $ch")).withIndex()) {
                out.add(TraceLevel(idBase + out.size, s.map { Pt(x0 + it.x * bw, y0 + it.y * yScale * h) }, emptyList(), smooth = false))
            }
        }
        return out
    }
}

/** Builds the [Letter] the tracing screen plays for a word (one long letter made of all the words' strokes). */
fun Word.toLetter(): Letter = Letter(
    id = 1000 + id, ch = text[0], strokes = WordBox.strokes(text, id * 100),
    label = text, speech = text, panel = PanelBox(WordBox.X, WordBox.Y, WordBox.W, WordBox.H),
    tier = ((text.length - 2) / 9f).coerceIn(0f, 1f),
)

/** Word progress, stored separately from the letters (key word_completed). */
data class WordProgress(val completed: Set<Int> = emptySet()) {
    val stars: Int get() = completed.count { it in 1..WordBank.count }
    fun complete(id: Int) = if (id in 1..WordBank.count) copy(completed = completed + id) else this
    fun clearProgress() = WordProgress()
}

fun wordProgressFromRaw(completed: Collection<String>?) =
    WordProgress(completed.orEmpty().mapNotNull { it.toIntOrNull() }.filter { it in 1..WordBank.count }.toSet())
