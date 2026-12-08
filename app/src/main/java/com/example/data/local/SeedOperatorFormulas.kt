package com.example.data.local

object SeedOperatorFormulas {
    val items: List<FormulaEntity> = listOf(
        FormulaEntity(
            id = "f_op_excel_01",
            topic = NetTopic.MS_EXCEL.key,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            titleBn = "SUM ও AVERAGE ফর্মুলা (যোগফল ও গড়)",
            formulaEn = "=SUM(B2:B20)   |   =AVERAGE(B2:B20)",
            exampleEn = "=SUM(C2:C10) => ২ থেকে ১০ নম্বর সেলের যোগফল",
            explanationBn = "Excel-এ যেকোনো ফর্মুলা সমান চিহ্ন (=) দিয়ে শুরু হয়। রেঞ্জের মাঝখানে কোলন (:) ব্যবহার করে একাধিক সেল একসাথে হিসাব করা হয়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_op_excel_02",
            topic = NetTopic.MS_EXCEL.key,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            titleBn = "IF কন্ডিশন ফর্মুলা (পাস/ফেল নির্ণয়)",
            formulaEn = "=IF(logical_test, value_if_true, value_if_false)",
            exampleEn = "=IF(D2>=40, \"Pass\", \"Fail\")",
            explanationBn = "শর্ত সত্য হলে প্রথম অংশ এবং মিথ্যা হলে দ্বিতীয় অংশ প্রদর্শিত হয়। সরকারি পরীক্ষার মার্কশিট ও গ্রেডিং শিটে এটি সবচেয়ে বেশি আসে।",
            version = 1
        ),
        FormulaEntity(
            id = "f_op_excel_03",
            topic = NetTopic.MS_EXCEL.key,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            titleBn = "COUNT, COUNTA ও COUNTIF ফাংশন",
            formulaEn = "=COUNT(range)  |  =COUNTA(range)  |  =COUNTIF(range, criteria)",
            exampleEn = "=COUNTIF(E2:E50, \">80\") => ৮০-এর বেশি পাওয়া শিক্ষার্থীর সংখ্যা",
            explanationBn = "COUNT শুধু সংখ্যা গোনে, COUNTA ফাঁকা বাদে সব ডেটা (টেক্সট+সংখ্যা) গোনে, এবং COUNTIF নির্দিষ্ট শর্ত অনুযায়ী গণনা করে।",
            version = 1
        ),
        FormulaEntity(
            id = "f_op_excel_04",
            topic = NetTopic.MS_EXCEL.key,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            titleBn = "SUMIF শর্তসাপেক্ষ যোগফল",
            formulaEn = "=SUMIF(criteria_range, criteria, sum_range)",
            exampleEn = "=SUMIF(A2:A20, \"Dhaka\", C2:C20)",
            explanationBn = "নির্দিষ্ট শর্ত (যেমন 'Dhaka' শাখা) পূরণকারী সারিগুলোর সংশ্লিষ্ট টাকার কলামের যোগফল বের করতে ব্যবহৃত হয়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_op_excel_05",
            topic = NetTopic.MS_EXCEL.key,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            titleBn = "VLOOKUP ও XLOOKUP ফাংশন",
            formulaEn = "=VLOOKUP(lookup_value, table_array, col_index_num, [FALSE/0])",
            exampleEn = "=VLOOKUP(A2, Sheet2!A:D, 3, FALSE)",
            explanationBn = "বড় টেবিল থেকে আইডি বা রোল নম্বর মিলিয়ে নির্দিষ্ট কলামের তথ্য (Exact Match: FALSE বা 0) খুঁজে বের করতে ব্যবহৃত হয়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_op_excel_06",
            topic = NetTopic.MS_EXCEL.key,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            titleBn = "Absolute Cell Reference ($ চিহ্ন)",
            formulaEn = "=\$A\$1 * B2   (Press F4 to toggle \$)",
            exampleEn = "=\$C\$1*D2 (ভ্যাট বা হার ফিক্সড রাখতে)",
            explanationBn = "কলাম ও সারির আগে ডলার ($) চিহ্ন দিলে ফর্মুলা ড্র্যাগ বা কপি করলেও রেফারেন্স সেল পরিবর্তন হয় না।",
            version = 1
        ),
        FormulaEntity(
            id = "f_op_word_01",
            topic = NetTopic.MS_WORD.key,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            titleBn = "MS Word অপরিহার্য শর্টকাটসমূহ",
            formulaEn = "Ctrl+B (Bold) | Ctrl+E (Center) | Ctrl+J (Justify) | Ctrl+Shift+N (Normal)",
            exampleEn = "F12 = Save As | Ctrl+Enter = Page Break | Ctrl+H = Find & Replace",
            explanationBn = "অফিশিয়াল চিঠি, প্রতিবেদন ও টেবিল দ্রুত ফরম্যাট করতে Alignment (L/E/R/J) এবং Save As (F12) শর্টকাট মুখস্থ রাখা জরুরি।",
            version = 1
        ),
        FormulaEntity(
            id = "f_op_word_02",
            topic = NetTopic.MS_WORD.key,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            titleBn = "Mail Merge প্রক্রিয়া (একাধিক ব্যক্তির চিঠি)",
            formulaEn = "Mailings -> Start Mail Merge -> Select Recipients -> Insert Merge Field -> Finish",
            exampleEn = "Word Letter + Excel Recipient List => Auto-generated Individual Letters",
            explanationBn = "একই ফরম্যাটের চিঠি, প্রবেশপত্র বা আমন্ত্রণপত্র একসাথে শত শত ঠিকানায় আলাদা নামে তৈরি করতে Mail Merge ব্যবহৃত হয়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_op_ppt_01",
            topic = NetTopic.MS_POWERPOINT.key,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            titleBn = "PowerPoint স্লাইড ও প্রেজেন্টেশন শর্টকাট",
            formulaEn = "Ctrl+M (New Slide) | F5 (Start from 1st) | Shift+F5 (Current Slide) | Ctrl+D (Duplicate)",
            exampleEn = "Slide Master: View -> Slide Master (সব স্লাইডে একসাথে লোগো/ফন্ট)",
            explanationBn = "কনফিউশন এড়াতে মনে রাখুন: Ctrl+N নতুন ফাইল খোলে, আর Ctrl+M একই প্রেজেন্টেশনে নতুন স্লাইড যুক্ত করে।",
            version = 1
        ),
        FormulaEntity(
            id = "f_op_typing_01",
            topic = NetTopic.TYPING_BANGLA.key,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            titleBn = "বিজয় ও ইউনিকোড টাইপিং সূত্র",
            formulaEn = "Alt+Ctrl+B (Bijoy) | Alt+Ctrl+V (Unicode) | Ctrl+M / F12 (Avro)",
            exampleEn = "ক্ষ = ক + ্ (g) + ষ | ঞ্ছ = ঞ + গ + ছ | যুক্তবর্ণ লিংক = g",
            explanationBn = "বিজয় ক্লাসিক (SutonnyMJ) ও ইউনিকোড (NikoshBAN / SolaimanLipi) সুইচ শর্টকাট এবং যুক্তবর্ণ লিংক কী 'g' সরকারি প্র্যাকটিক্যাল পরীক্ষায় আসে।",
            version = 1
        ),
        FormulaEntity(
            id = "f_op_typing_02",
            topic = NetTopic.TYPING_BANGLA.key,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            titleBn = "টাইপিং স্পিড (WPM ও Net WPM) সূত্র",
            formulaEn = "Gross WPM = (Total Keystrokes / 5) / Minutes  |  Net WPM = Gross WPM - (Errors / Minutes)",
            exampleEn = "5 mins-এ 1000 Keystrokes ও 10 ভুল => Gross=40, Net = 40 - 2 = 38 WPM",
            explanationBn = "স্ট্যান্ডার্ড টাইপিং টেস্টে প্রতি ৫টি ক্যারেক্টারকে (স্পেসসহ) ১টি শব্দ (Word) হিসেবে ধরা হয়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_op_os_01",
            topic = NetTopic.OS_WINDOWS.key,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            titleBn = "Windows ও সিস্টেম শর্টকাটসমূহ",
            formulaEn = "Win+E (Explorer) | Win+L (Lock) | Win+R (Run) | Ctrl+Shift+Esc (Task Manager)",
            exampleEn = "Win+Shift+S (Snipping) | Alt+Tab (Switch App) | Shift+Del (Permanent Delete)",
            explanationBn = "সিস্টেম লক, দ্রুত রান কমান্ড (cmd, msconfig, winword, excel) এবং স্থায়ীভাবে ফাইল মুছতে Shift+Delete ব্যবহৃত হয়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_op_hw_01",
            topic = NetTopic.HARDWARE_PRINTER.key,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            titleBn = "ডিজিটাল স্টোরেজ ও মেমোরি রূপান্তর",
            formulaEn = "1 Byte = 8 Bits | 1 KB = 1024 Bytes | 1 MB = 1024 KB | 1 GB = 1024 MB | 1 TB = 1024 GB",
            exampleEn = "2 GB = 2 x 1024 = 2048 MB | 1 Nibble = 4 Bits",
            explanationBn = "বাইনারি মেমোরি হিসাব ২-এর ঘাত (1024 = 2^10) অনুযায়ী বাড়ে। এটি কম্পিউটার অপারেটর লিখিত ও MCQ-এর কমন প্রশ্ন।",
            version = 1
        ),
        FormulaEntity(
            id = "f_op_hw_02",
            topic = NetTopic.HARDWARE_PRINTER.key,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            titleBn = "প্রিন্টার ও স্ক্যানার মেট্রিক্স (DPI ও PPM)",
            formulaEn = "DPI = Dots Per Inch (Print/Scan Resolution)  |  PPM = Pages Per Minute (Print Speed)",
            exampleEn = "Laser Printer = Toner Powder + Fuser | Inkjet = Liquid Ink",
            explanationBn = "প্রিন্টারের গতি PPM-এ এবং ছবির স্বচ্ছতা DPI-তে মাপা হয়। ডকুমেন্ট প্রিন্টের আগে Ctrl+P এবং Print Preview যাচাই করা হয়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_op_cyber_01",
            topic = NetTopic.INTERNET_CYBER.key,
            track = StudyTrack.COMPUTER_OPERATOR.key,
            titleBn = "ই-মেইল CC বনাম BCC পার্থক্য",
            formulaEn = "To (Primary) | CC = Carbon Copy (Visible to all) | BCC = Blind Carbon Copy (Hidden)",
            exampleEn = "অফিশিয়াল গোপন কপিতে BCC ব্যবহার করলে অন্য প্রাপকরা ঠিকানা দেখতে পান না।",
            explanationBn = "সরকার ও ব্যাংকের দাপ্তরিক মেইল আদান-প্রদানে প্রাপকের গোপনীয়তা রক্ষায় BCC ব্যবহার করা অত্যন্ত গুরুত্বপূর্ণ।",
            version = 1
        )
    )
}
