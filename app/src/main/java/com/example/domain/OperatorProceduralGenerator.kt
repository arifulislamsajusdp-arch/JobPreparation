package com.example.domain

import com.example.data.local.NetTopic
import com.example.data.local.QuestionEntity
import com.example.data.local.StudyTrack
import java.util.Locale
import kotlin.random.Random

/**
 * Parameterized procedural question factory for Computer Operator job preparation
 * (MS Word, MS Excel, PowerPoint, Typing, Windows/Linux OS, Hardware/Printer, Internet/Cyber, Viva).
 * Designed for billions of unique combinations with verified answers and 4 distinct options.
 */
object OperatorProceduralGenerator {

    fun generateForTopic(
        id: String,
        topic: NetTopic,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        return when (topic) {
            NetTopic.MS_EXCEL -> generateExcelQuestion(id, difficultyKey, questionTypeKey, rng)
            NetTopic.MS_WORD -> generateWordQuestion(id, difficultyKey, questionTypeKey, rng)
            NetTopic.MS_POWERPOINT -> generatePowerPointQuestion(id, difficultyKey, questionTypeKey, rng)
            NetTopic.TYPING_BANGLA -> generateTypingQuestion(id, difficultyKey, questionTypeKey, rng)
            NetTopic.OS_WINDOWS -> generateOsQuestion(id, difficultyKey, questionTypeKey, rng)
            NetTopic.HARDWARE_PRINTER -> generateHardwareStorageQuestion(id, difficultyKey, questionTypeKey, rng)
            NetTopic.INTERNET_CYBER -> generateInternetCyberQuestion(id, difficultyKey, questionTypeKey, rng)
            else -> generateOperatorVivaQuestion(id, difficultyKey, questionTypeKey, rng)
        }
    }

    private fun generateExcelQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val col = ('B' + rng.nextInt(8))
        val startRow = rng.nextInt(2, 12)
        return when (rng.nextInt(4)) {
            0 -> {
                val count = 4
                val v1 = rng.nextInt(15, 95)
                val v2 = rng.nextInt(15, 95)
                val v3 = rng.nextInt(15, 95)
                val v4 = rng.nextInt(15, 95)
                val sum = v1 + v2 + v3 + v4
                val endRow = startRow + count - 1
                val useAvg = rng.nextBoolean()
                if (useAvg) {
                    val avg = sum / 4.0
                    val avgStr = if (sum % 4 == 0) "${sum / 4}" else String.format(Locale.US, "%.2f", avg)
                    val qPrompt = "Excel শিটে $col$startRow=$v1, $col${startRow + 1}=$v2, $col${startRow + 2}=$v3 এবং $col$endRow=$v4 হলে =AVERAGE($col$startRow:$col$endRow) এবং =SUM($col$startRow:$col$endRow)-এর মান কত?"
                    val ans = "SUM = $sum এবং AVERAGE = $avgStr (মোট যোগফল $sum কে ৪টি সেল দিয়ে ভাগ)।"
                    val options = buildOptions(
                        correct = "SUM = $sum, AVG = $avgStr",
                        distractors = listOf(
                            "SUM = ${sum + 12}, AVG = ${String.format(Locale.US, "%.2f", (sum + 12) / 4.0)}",
                            "SUM = ${sum - 8}, AVG = ${String.format(Locale.US, "%.2f", (sum - 8) / 4.0)}",
                            "SUM = $sum, AVG = ${String.format(Locale.US, "%.2f", sum / 3.0)}"
                        ),
                        rng = rng
                    )
                    QuestionEntity(
                        id = id,
                        track = StudyTrack.COMPUTER_OPERATOR.key,
                        topic = NetTopic.MS_EXCEL.key,
                        questionType = questionTypeKey,
                        difficulty = difficultyKey,
                        questionBn = qPrompt,
                        answerBn = ans,
                        explanationBn = "Excel-এ AVERAGE(range) সব সংখ্যার যোগফলকে মোট সংখ্যাসূচক সেলের সংখ্যা দিয়ে ভাগ করে।",
                        englishFormulaOrCli = "=SUM($col$startRow:$col$endRow)=$sum | =AVERAGE($col$startRow:$col$endRow)=$avgStr",
                        mcqOptionsJoined = options.first.joinToString("||"),
                        correctOptionIndex = options.second,
                        keywordsEnOrBn = "$sum,$avgStr,sum,average",
                        tags = "Auto-Generated,Operator,MS Excel,Formula",
                        version = 100
                    )
                } else {
                    val passMark = listOf(33, 40, 50, 60)[rng.nextInt(4)]
                    val passCount = listOf(v1, v2, v3, v4).count { it >= passMark }
                    val qPrompt = "একটি মার্কশিটে $col$startRow:$col$endRow সেলে নম্বরগুলো যথাক্রমে $v1, $v2, $v3, $v4 হলে =COUNTIF($col$startRow:$col$endRow, \">=$passMark\") ফর্মুলার ফলাফল কী হবে?"
                    val ans = "ফলাফল হবে $passCount, কারণ $passMark বা তার বেশি নম্বর পেয়েছে ${passCount}টি সেল।"
                    val options = buildOptions(
                        correct = "$passCount",
                        distractors = listOf(
                            "${(passCount + 1).coerceAtMost(4)}",
                            "${(passCount - 1).coerceAtLeast(0)}",
                            "4টি সেল (সবগুলো)"
                        ).map { if (it == "$passCount") "${passCount + 2}" else it },
                        rng = rng
                    )
                    QuestionEntity(
                        id = id,
                        track = StudyTrack.COMPUTER_OPERATOR.key,
                        topic = NetTopic.MS_EXCEL.key,
                        questionType = questionTypeKey,
                        difficulty = difficultyKey,
                        questionBn = qPrompt,
                        answerBn = ans,
                        explanationBn = "COUNTIF(range, criteria) কেবল শর্ত (\">=$passMark\") পূরণকারী সেলগুলো গণনা করে।",
                        englishFormulaOrCli = "=COUNTIF($col$startRow:$col$endRow, \">=$passMark\") => $passCount",
                        mcqOptionsJoined = options.first.joinToString("||"),
                        correctOptionIndex = options.second,
                        keywordsEnOrBn = "$passCount,countif,$passMark",
                        tags = "Auto-Generated,Operator,MS Excel,COUNTIF",
                        version = 100
                    )
                }
            }
            1 -> {
                val threshold = listOf(500, 1000, 2500, 5000)[rng.nextInt(4)]
                val bonusPct = listOf(5, 10, 15, 20)[rng.nextInt(4)]
                val salaryCell = "$col$startRow"
                val qPrompt = "Excel-এ $salaryCell সেলের বেতন বা বিক্রয় $threshold টাকার বেশি হলে $bonusPct% বোনাস এবং নতুবা 0 দেখাতে সঠিক IF ফর্মুলা কোনটি?"
                val formula = "=IF($salaryCell>$threshold, $salaryCell*$bonusPct%, 0)"
                val ans = "সঠিক ফর্মুলা হলো $formula।"
                val options = buildOptions(
                    correct = formula,
                    distractors = listOf(
                        "=SUM($salaryCell>$threshold, $bonusPct%)",
                        "=IF($salaryCell=$threshold; 0)",
                        "=COUNTIF($salaryCell, \">$threshold\")"
                    ),
                    rng = rng
                )
                QuestionEntity(
                    id = id,
                    track = StudyTrack.COMPUTER_OPERATOR.key,
                    topic = NetTopic.MS_EXCEL.key,
                    questionType = questionTypeKey,
                    difficulty = difficultyKey,
                    questionBn = qPrompt,
                    answerBn = ans,
                    explanationBn = "IF ফাংশনের গঠন: =IF(শর্ত, সত্য হলে মান, মিথ্যা হলে মান)।",
                    englishFormulaOrCli = formula,
                    mcqOptionsJoined = options.first.joinToString("||"),
                    correctOptionIndex = options.second,
                    keywordsEnOrBn = "if,$salaryCell,$threshold,$bonusPct",
                    tags = "Auto-Generated,Operator,MS Excel,IF",
                    version = 100
                )
            }
            2 -> {
                val empCount = rng.nextInt(15, 180)
                val endRow = startRow + empCount
                val lookupCol = rng.nextInt(2, 6)
                val qPrompt = "একটি অফিসে A$startRow:F$endRow টেবিলে $empCount জন কর্মীর তথ্য আছে। $col$startRow সেলের আইডি খুঁজে $lookupCol নম্বর কলাম থেকে বেতন/পদবি আনতে সঠিক VLOOKUP কোনটি?"
                val formula = "=VLOOKUP($col$startRow, \$A\$$startRow:\$F\$$endRow, $lookupCol, FALSE)"
                val ans = "নিখুঁত ম্যাচের জন্য `FALSE` (বা 0) দিয়ে `$formula` লিখতে হবে।"
                val options = buildOptions(
                    correct = formula,
                    distractors = listOf(
                        "=HLOOKUP($col$startRow, A$startRow:F$endRow, $lookupCol, TRUE)",
                        "=SUMIF(A$startRow:F$endRow, $col$startRow)",
                        "=MATCH($col$startRow, $lookupCol, FALSE)"
                    ),
                    rng = rng
                )
                QuestionEntity(
                    id = id,
                    track = StudyTrack.COMPUTER_OPERATOR.key,
                    topic = NetTopic.MS_EXCEL.key,
                    questionType = questionTypeKey,
                    difficulty = difficultyKey,
                    questionBn = qPrompt,
                    answerBn = ans,
                    explanationBn = "টেবিলের রেঞ্জ $ দিয়ে লক করলে ফর্মুলা নিচে ড্র্যাগ করলেও টেবিল রেঞ্জ সরে যায় না।",
                    englishFormulaOrCli = formula,
                    mcqOptionsJoined = options.first.joinToString("||"),
                    correctOptionIndex = options.second,
                    keywordsEnOrBn = "vlookup,false,$lookupCol",
                    tags = "Auto-Generated,Operator,MS Excel,VLOOKUP",
                    version = 100
                )
            }
            else -> {
                val n1 = rng.nextInt(12, 90)
                val n2 = rng.nextInt(12, 90)
                val n3 = rng.nextInt(12, 90)
                val maxVal = maxOf(n1, n2, n3)
                val minVal = minOf(n1, n2, n3)
                val qPrompt = "Excel-এ $col$startRow=$n1, $col${startRow + 1}=$n2 এবং $col${startRow + 2}=$n3 হলে =MAX($col$startRow:$col${startRow + 2}) - MIN($col$startRow:$col${startRow + 2}) এর মান কত?"
                val diff = maxVal - minVal
                val ans = "সর্বোচ্চ $maxVal থেকে সর্বনিম্ন $minVal বিয়োগ করলে উত্তর হবে $diff।"
                val options = buildOptions(
                    correct = "$diff ($maxVal - $minVal)",
                    distractors = listOf(
                        "${maxVal + minVal} ($maxVal + $minVal)",
                        "${n1 + n2 + n3} (মোট যোগফল)",
                        "${maxVal * 2} (সর্বোচ্চের দ্বিগুণ)"
                    ),
                    rng = rng
                )
                QuestionEntity(
                    id = id,
                    track = StudyTrack.COMPUTER_OPERATOR.key,
                    topic = NetTopic.MS_EXCEL.key,
                    questionType = questionTypeKey,
                    difficulty = difficultyKey,
                    questionBn = qPrompt,
                    answerBn = ans,
                    explanationBn = "MAX() রেঞ্জের বড় সংখ্যা এবং MIN() সবচেয়ে ছোট সংখ্যা ফেরত দেয়।",
                    englishFormulaOrCli = "=MAX($col$startRow:$col${startRow + 2}) - MIN($col$startRow:$col${startRow + 2}) = $diff",
                    mcqOptionsJoined = options.first.joinToString("||"),
                    correctOptionIndex = options.second,
                    keywordsEnOrBn = "$diff,$maxVal,$minVal,max,min",
                    tags = "Auto-Generated,Operator,MS Excel,MAX,MIN",
                    version = 100
                )
            }
        }
    }

    private fun generateWordQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val copies = rng.nextInt(2, 25)
        val pages = rng.nextInt(4, 36)
        return if (rng.nextInt(3) == 0) {
            val sheetsPerCopy = (pages + 1) / 2
            val totalSheets = sheetsPerCopy * copies
            val qPrompt = "একটি $pages পৃষ্ঠার দাপ্তরিক প্রতিবেদন 'Print on Both Sides (Duplex)' মোডে $copies কপি প্রিন্ট করলে মোট কতটি A4 কাগজের শীট লাগবে?"
            val ans = "উভয় পাশে প্রিন্ট করলে প্রতি কপিতে $sheetsPerCopy শীট এবং $copies কপিতে মোট $totalSheets টি শীট লাগবে।"
            val options = buildOptions(
                correct = "$totalSheets টি শীট",
                distractors = listOf(
                    "${pages * copies} টি শীট",
                    "${totalSheets + copies * 2} টি শীট",
                    "${(pages / 4 + 1) * copies} টি শীট"
                ),
                rng = rng
            )
            QuestionEntity(
                id = id,
                track = StudyTrack.COMPUTER_OPERATOR.key,
                topic = NetTopic.MS_WORD.key,
                questionType = questionTypeKey,
                difficulty = difficultyKey,
                questionBn = qPrompt,
                answerBn = ans,
                explanationBn = "প্রতিটি শীটে ২টি পৃষ্ঠা প্রিন্ট হয়, তাই ceil(পৃষ্ঠা / ২) × কপি সংখ্যা = মোট শীট।",
                englishFormulaOrCli = "Sheets = ceil($pages / 2) x $copies = $totalSheets",
                mcqOptionsJoined = options.first.joinToString("||"),
                correctOptionIndex = options.second,
                keywordsEnOrBn = "$totalSheets,$sheetsPerCopy,duplex",
                tags = "Auto-Generated,Operator,MS Word,Print",
                version = 100
            )
        } else {
            data class WordTask(val taskBn: String, val shortcut: String, val descBn: String)
            val tasks = listOf(
                WordTask("ডকুমেন্টে Find & Replace ডায়ালগ খোলা", "Ctrl + H", "পুরোনো শব্দ খুঁজে নতুন শব্দ দিয়ে প্রতিস্থাপন করতে"),
                WordTask("টেক্সটকে সাবস্ক্রিপ্ট (যেমন H₂O) করা", "Ctrl + =", "রাসায়নিক সংকেত বা নিচের সূচক লিখতে"),
                WordTask("টেক্সটকে সুপারস্ক্রিপ্ট (যেমন a²) করা", "Ctrl + Shift + +", "গণিতের ঘাত বা তারিখ লিখতে"),
                WordTask("১.৫ লাইন স্পেসিং (1.5 Line Spacing) দেওয়া", "Ctrl + 5", "সরকারি চিঠি ও নথির প্যারার মাঝে ১.৫ স্পেস রাখতে"),
                WordTask("ডকুমেন্ট নতুন নামে বা PDF-এ Save As করা", "F12", "মূল ফাইল অপরিবর্তিত রেখে নতুন কপি সংরক্ষণে"),
                WordTask("হাইপারলিংক (Insert Hyperlink) যুক্ত করা", "Ctrl + K", "টেক্সটের সাথে ওয়েবসাইট বা অন্য ফাইলের লিংক যুক্ত করতে"),
                WordTask("কার্সরের জায়গা থেকে Page Break দেওয়া", "Ctrl + Enter", "পরবর্তী অধ্যায় নতুন পৃষ্ঠা থেকে শুরু করতে")
            )
            val picked = tasks[rng.nextInt(tasks.size)]
            val others = tasks.filter { it != picked }.shuffled(rng).take(3)
            val docNo = rng.nextInt(101, 999)
            val qPrompt = "অফিশিয়াল নথি #$docNo সম্পাদনার সময় '${picked.taskBn}' কাজের জন্য MS Word-এ কোন শর্টকাট কী চাপবেন?"
            val ans = "${picked.shortcut} ব্যবহার করতে হবে (${picked.descBn})।"
            val options = buildOptions(
                correct = picked.shortcut,
                distractors = others.map { it.shortcut },
                rng = rng
            )
            QuestionEntity(
                id = id,
                track = StudyTrack.COMPUTER_OPERATOR.key,
                topic = NetTopic.MS_WORD.key,
                questionType = questionTypeKey,
                difficulty = difficultyKey,
                questionBn = qPrompt,
                answerBn = ans,
                explanationBn = "দ্রুত ও নির্ভুল নথি তৈরিতে ${picked.shortcut} শর্টকাটটি সরাসরি ব্যবহৃত হয়।",
                englishFormulaOrCli = "${picked.shortcut} => ${picked.taskBn}",
                mcqOptionsJoined = options.first.joinToString("||"),
                correctOptionIndex = options.second,
                keywordsEnOrBn = "${picked.shortcut.lowercase()},word,shortcut",
                tags = "Auto-Generated,Operator,MS Word,Shortcut",
                version = 100
            )
        }
    }

    private fun generatePowerPointQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val slideNum = rng.nextInt(2, 45)
        data class PptFact(val scenario: String, val answer: String, val detail: String)
        val scenarios = listOf(
            PptFact(
                "প্রেজেন্টেশনের $slideNum নম্বর স্লাইডে থাকা অবস্থায় ঠিক তার পরেই একটি নতুন স্লাইড যোগ করতে কোন শর্টকাট চাপবেন?",
                "Ctrl + M",
                "Ctrl + M নতুন স্লাইড যোগ করে এবং Ctrl + D বর্তমান স্লাইড বা অবজেক্ট ডুপ্লিকেট করে।"
            ),
            PptFact(
                "$slideNum নম্বর স্লাইড থেকে সরাসরি পূর্ণস্ক্রিন Slide Show শুরু করতে কোন শর্টকাট ব্যবহার করবেন?",
                "Shift + F5",
                "F5 দিলে ১ নম্বর স্লাইড থেকে এবং Shift + F5 দিলে বর্তমান ($slideNum নম্বর) স্লাইড থেকে শো শুরু হয়।"
            ),
            PptFact(
                "৫০টি স্লাইডের সবগুলোতে এক ক্লিকে অফিসের লোগো ও নির্দিষ্ট ফন্ট সেট করতে PowerPoint-এর কোন ভিউ ব্যবহার করবেন?",
                "Slide Master (View -> Slide Master)",
                "Slide Master-এ করা পরিবর্তন প্রেজেন্টেশনের সব সম্পর্কিত স্লাইডে স্বয়ংক্রিয়ভাবে প্রযোজ্য হয়।"
            ),
            PptFact(
                "একটি স্লাইডের নির্দিষ্ট শেপ বা চার্টে প্রবেশ ও প্রস্থানের মোশন ইফেক্ট দিতে কোন মেনু ব্যবহার করা হয়?",
                "Animations ট্যাব",
                "Animations অবজেক্টের ওপর কাজ করে এবং Transitions পুরো স্লাইড পরিবর্তনে কাজ করে।"
            )
        )
        val picked = scenarios[rng.nextInt(scenarios.size)]
        val others = scenarios.filter { it != picked }.map { it.answer }
        val options = buildOptions(picked.answer, others, rng)
        return QuestionEntity(
            id = id,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            topic = NetTopic.MS_POWERPOINT.key,
            questionType = questionTypeKey,
            difficulty = difficultyKey,
            questionBn = picked.scenario,
            answerBn = "${picked.answer} — ${picked.detail}",
            explanationBn = picked.detail,
            englishFormulaOrCli = "PowerPoint: ${picked.answer}",
            mcqOptionsJoined = options.first.joinToString("||"),
            correctOptionIndex = options.second,
            keywordsEnOrBn = picked.answer.lowercase(),
            tags = "Auto-Generated,Operator,PowerPoint",
            version = 100
        )
    }

    private fun generateTypingQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val minutes = listOf(5, 10, 12, 15)[rng.nextInt(4)]
        val words = rng.nextInt(22, 65) * minutes
        val errors = rng.nextInt(1, 5) * minutes
        val grossWpm = words / minutes
        val netWpm = (grossWpm - (errors / minutes)).coerceAtLeast(1)
        val keystrokes = words * 5

        val qPrompt = "একটি টাইপিং পরীক্ষায় প্রার্থী $minutes মিনিটে মোট ${keystrokes}টি কী-স্ট্রোক (${words}টি শব্দ) টাইপ করে ${errors}টি ভুল করেছেন। তাঁর Gross WPM এবং Net WPM কত?"
        val ans = "Gross WPM = $grossWpm WPM এবং Net WPM = $netWpm WPM (কারণ ${errors}টি ভুলের জন্য প্রতি মিনিটে ${errors / minutes} পেনাল্টি)।"
        val options = buildOptions(
            correct = "Gross: $grossWpm WPM, Net: $netWpm WPM",
            distractors = listOf(
                "Gross: ${grossWpm + 8} WPM, Net: ${netWpm + 6} WPM",
                "Gross: $netWpm WPM, Net: ${(netWpm - 4).coerceAtLeast(1)} WPM",
                "Gross: ${words / 2} WPM, Net: ${words / 3} WPM"
            ),
            rng = rng
        )
        return QuestionEntity(
            id = id,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            topic = NetTopic.TYPING_BANGLA.key,
            questionType = questionTypeKey,
            difficulty = difficultyKey,
            questionBn = qPrompt,
            answerBn = ans,
            explanationBn = "প্রতি ৫টি কী-স্ট্রোক = ১টি শব্দ। Gross WPM = শব্দ / মিনিট এবং Net WPM = Gross WPM - (ভুল / মিনিট)।",
            englishFormulaOrCli = "Gross=($keystrokes/5)/$minutes=$grossWpm | Net=$grossWpm-($errors/$minutes)=$netWpm WPM",
            mcqOptionsJoined = options.first.joinToString("||"),
            correctOptionIndex = options.second,
            keywordsEnOrBn = "$grossWpm,$netWpm,wpm",
            tags = "Auto-Generated,Operator,Typing,WPM",
            version = 100
        )
    }

    private fun generateOsQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val batchNo = rng.nextInt(10, 999)
        data class OsAction(val actionBn: String, val command: String, val whyBn: String)
        val actions = listOf(
            OsAction("কম্পিউটার দ্রুত লক করা (ডেস্ক ছেড়ে যাওয়ার সময়)", "Win + L", "অন্য কেউ অনুমতি ছাড়া নথি দেখতে পারবে না"),
            OsAction("Clipboard History (আগে কপি করা একাধিক লেখা) দেখা", "Win + V", "একাধিক কপি করা টেক্সট পেস্ট করার জন্য"),
            OsAction("কমান্ড প্রম্পট (CMD) চালু করতে Run ডায়ালগে লেখা", "Win + R -> cmd", "সিস্টেম ও নেটওয়ার্ক কমান্ড চালানোর জন্য"),
            OsAction("ফাইল Recycle Bin ছাড়াই স্থায়ীভাবে মুছে ফেলা", "Shift + Delete", "অপ্রয়োজনীয় বড় ফাইল সরাসরি ডিলিট করতে"),
            OsAction("আটকে যাওয়া সফটওয়্যার বন্ধ করতে Task Manager খোলা", "Ctrl + Shift + Esc", "প্রসেস মনিটর ও End Task করতে"),
            OsAction("ফাইল বা ফোল্ডার Rename (নাম পরিবর্তন) করা", "F2", "দ্রুত ফাইল নাম ঠিক করতে")
        )
        val picked = actions[rng.nextInt(actions.size)]
        val others = actions.filter { it != picked }.shuffled(rng).take(3)
        val qPrompt = "অফিস ডেস্ক #$batchNo-এ কাজ করার সময় '${picked.actionBn}' এর জন্য দ্রুততম Windows শর্টকাট বা কমান্ড কোনটি?"
        val ans = "${picked.command} — এটি ${picked.whyBn} ব্যবহৃত হয়।"
        val options = buildOptions(
            correct = picked.command,
            distractors = others.map { it.command },
            rng = rng
        )
        return QuestionEntity(
            id = id,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            topic = NetTopic.OS_WINDOWS.key,
            questionType = questionTypeKey,
            difficulty = difficultyKey,
            questionBn = qPrompt,
            answerBn = ans,
            explanationBn = picked.whyBn,
            englishFormulaOrCli = "${picked.command} -> ${picked.actionBn}",
            mcqOptionsJoined = options.first.joinToString("||"),
            correctOptionIndex = options.second,
            keywordsEnOrBn = picked.command.lowercase(),
            tags = "Auto-Generated,Operator,Windows,OS",
            version = 100
        )
    }

    private fun generateHardwareStorageQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        return when (rng.nextInt(2)) {
            0 -> {
                // Storage conversion across arbitrary GB -> MB or MB -> KB
                val gb = rng.nextInt(2, 65)
                val mb = gb * 1024
                val qPrompt = "একটি অফিস পেনড্রাইভ বা RAM-এর ধারণক্ষমতা $gb GB হলে বাইনারি হিসাবে তা কত মেগাবাইট (MB)-এর সমান?"
                val ans = "$gb GB = $gb × 1024 = $mb MB।"
                val options = buildOptions(
                    correct = "$mb MB",
                    distractors = listOf(
                        "${gb * 1000} MB",
                        "${gb * 512} MB",
                        "${gb * 2048} MB"
                    ),
                    rng = rng
                )
                QuestionEntity(
                    id = id,
                    track = StudyTrack.COMPUTER_OPERATOR.key,
                    topic = NetTopic.HARDWARE_PRINTER.key,
                    questionType = questionTypeKey,
                    difficulty = difficultyKey,
                    questionBn = qPrompt,
                    answerBn = ans,
                    explanationBn = "ডিজিটাল মেমোরি হিসাবে 1 GB = 1024 MB (2^10)।",
                    englishFormulaOrCli = "$gb GB x 1024 = $mb MB",
                    mcqOptionsJoined = options.first.joinToString("||"),
                    correctOptionIndex = options.second,
                    keywordsEnOrBn = "$mb,1024,mb",
                    tags = "Auto-Generated,Operator,Hardware,Storage",
                    version = 100
                )
            }
            else -> {
                // Decimal to Binary conversion (1..255)
                val decimal = rng.nextInt(12, 250)
                val binary = Integer.toBinaryString(decimal)
                val qPrompt = "দশমিক সংখ্যা ($decimal)₁₀-কে বাইনারি (Binary) সংখ্যায় রূপান্তর করলে মান কত হবে?"
                val ans = "($decimal)₁₀ এর বাইনারি মান হলো ($binary)₂।"
                val options = buildOptions(
                    correct = "($binary)₂",
                    distractors = listOf(
                        "(${Integer.toBinaryString(decimal + 1)})₂",
                        "(${Integer.toBinaryString((decimal - 2).coerceAtLeast(2))})₂",
                        "(${Integer.toBinaryString(decimal xor 3)})₂"
                    ),
                    rng = rng
                )
                QuestionEntity(
                    id = id,
                    track = StudyTrack.COMPUTER_OPERATOR.key,
                    topic = NetTopic.HARDWARE_PRINTER.key,
                    questionType = questionTypeKey,
                    difficulty = difficultyKey,
                    questionBn = qPrompt,
                    answerBn = ans,
                    explanationBn = "দশমিক সংখ্যাকে ক্রমাগত ২ দিয়ে ভাগ করে নিচ থেকে ওপরে ভাগশেষ সাজালে বাইনারি সংখ্যা পাওয়া যায়।",
                    englishFormulaOrCli = "($decimal)_10 = ($binary)_2 | Hex: 0x${decimal.toString(16).uppercase()}",
                    mcqOptionsJoined = options.first.joinToString("||"),
                    correctOptionIndex = options.second,
                    keywordsEnOrBn = "$binary,binary,$decimal",
                    tags = "Auto-Generated,Operator,Binary,Number System",
                    version = 100
                )
            }
        }
    }

    private fun generateInternetCyberQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val empId = rng.nextInt(100, 999)
        data class CyberFact(val prompt: String, val answer: String, val why: String)
        val facts = listOf(
            CyberFact(
                "কর্মকর্তা #$empId-কে ই-মেইল পাঠানোর সময় আরও ৩ জনকে গোপনে কপি দিতে চান যাতে মূল প্রাপক তাঁদের ঠিকানা না দেখেন। কোন ফিল্ড ব্যবহার করবেন?",
                "BCC (Blind Carbon Copy)",
                "BCC ফিল্ডে থাকা ঠিকানাগুলো অন্য প্রাপকদের কাছে গোপন থাকে।"
            ),
            CyberFact(
                "একটি অজানা মেইল থেকে অফিস #$empId-এর অ্যাকাউন্ট ভেরিফাই করতে পাসওয়ার্ড চাওয়া হয়েছে। এই প্রতারণাকে কী বলে?",
                "Phishing (ফিশিং)",
                "নকল ওয়েবসাইট বা মেইল দিয়ে সংবেদনশীল তথ্য হাতিয়ে নেওয়াই Phishing।"
            ),
            CyberFact(
                "ওয়েবসাইটের URL-এ `http://` এর বদলে `https://` থাকলে ব্রাউজার এবং সার্ভারের মাঝে ডেটা কীভাবে যায়?",
                "TLS/SSL এনক্রিপ্টেড ও নিরাপদভাবে",
                "HTTPS ডেটা এনক্রিপ্ট করে রাখে, ফলে মাঝপথে কেউ পাসওয়ার্ড বা ফর্ম ডেটা পড়তে পারে না।"
            )
        )
        val picked = facts[rng.nextInt(facts.size)]
        val others = facts.filter { it != picked }.map { it.answer } + listOf("ফায়ারওয়াল বন্ধ করে দেওয়া")
        val options = buildOptions(picked.answer, others, rng)
        return QuestionEntity(
            id = id,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            topic = NetTopic.INTERNET_CYBER.key,
            questionType = questionTypeKey,
            difficulty = difficultyKey,
            questionBn = picked.prompt,
            answerBn = "${picked.answer} — ${picked.why}",
            explanationBn = picked.why,
            englishFormulaOrCli = picked.answer,
            mcqOptionsJoined = options.first.joinToString("||"),
            correctOptionIndex = options.second,
            keywordsEnOrBn = picked.answer.lowercase(),
            tags = "Auto-Generated,Operator,Internet,Cyber",
            version = 100
        )
    }

    private fun generateOperatorVivaQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val batchNo = rng.nextInt(1, 500)
        data class VivaScenario(val q: String, val a: String, val tip: String)
        val items = listOf(
            VivaScenario(
                "ভাইভা বোর্ড #$batchNo: আপনার তৈরি জরুরি Excel ফাইলটি হঠাৎ বিদ্যুৎ চলে গেলে যেন নষ্ট না হয় এবং পরদিন অন্য অফিসে খোলা যায়, তার জন্য কী করবেন?",
                "AutoRecover (প্রতি ১-৫ মিনিটে সেভ) চালু রাখব, UPS ব্যবহার করব, নিয়মিত Ctrl+S চাপব এবং PDF/ক্লাউড (OneDrive/Drive) ব্যাকআপ রাখব।",
                "দাপ্তরিক কাজের ধারাবাহিকতা বজায় রাখতে অফলাইন + ক্লাউড উভয় ব্যাকআপের কথা বলুন।"
            ),
            VivaScenario(
                "প্র্যাকটিক্যাল বোর্ড #$batchNo: একটি সরকারি চিঠিতে ১২ সাইজের Times New Roman ও বাংলায় Nikosh ফন্টে একই সাথে ১৫ জন জেলা প্রশাসককে আলাদা ঠিকানায় চিঠি পাঠাতে হলে কী করবেন?",
                "MS Word-এ Mail Merge ব্যবহার করে Excel-এর ১৫ জন প্রাপকের তালিকা যুক্ত করব এবং প্রিন্ট বা PDF-এ আলাদা কপি তৈরি করব।",
                "Mail Merge এবং Unicode (Nikosh) ফন্টের নাম পরিষ্কারভাবে উল্লেখ করুন।"
            ),
            VivaScenario(
                "ভাইভা বোর্ড #$batchNo: অফিসের কম্পিউটার হঠাৎ খুব ধীরগতি (Slow) হয়ে গেলে একজন অপারেটর হিসেবে প্রাথমিক কী কী পদক্ষেপ নেবেন?",
                "Task Manager (Ctrl+Shift+Esc) দিয়ে বেশি RAM/CPU নেওয়া প্রসেস চেক করব, অপ্রয়োজনীয় Startup অ্যাপ ও Temp ফাইল (`%temp%`) পরিষ্কার করব, ডিস্ক স্পেস দেখব এবং অ্যান্টিভাইরাস স্ক্যান করব।",
                "অব্যবহৃত প্রোগ্রাম বন্ধ ও ডিস্ক স্পেস যাচাই করাই সবচেয়ে কার্যকর প্রাথমিক ধাপ।"
            )
        )
        val picked = items[rng.nextInt(items.size)]
        val others = items.filter { it != picked }.map { it.a } + listOf("মনিটরের ব্রাইটনেস শূন্য করে রাখা")
        val options = buildOptions(picked.a, others, rng)
        return QuestionEntity(
            id = id,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            topic = NetTopic.OPERATOR_VIVA.key,
            questionType = questionTypeKey,
            difficulty = difficultyKey,
            questionBn = picked.q,
            answerBn = picked.a,
            explanationBn = picked.tip,
            englishFormulaOrCli = "Ctrl+S + AutoRecover + Task Manager + Mail Merge",
            mcqOptionsJoined = options.first.joinToString("||"),
            correctOptionIndex = options.second,
            keywordsEnOrBn = "backup,mail merge,task manager,pdf,nikosh",
            tags = "Auto-Generated,Operator,Viva,Govt",
            version = 100
        )
    }

    private fun buildOptions(
        correct: String,
        distractors: List<String>,
        rng: Random
    ): Pair<List<String>, Int> {
        val unique = distractors.filter { it != correct && it.isNotBlank() }.distinct().take(3)
        val all = (listOf(correct) + unique).shuffled(rng)
        return all to all.indexOf(correct).coerceAtLeast(0)
    }
}
