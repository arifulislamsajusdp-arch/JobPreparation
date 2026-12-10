package com.example.domain

import com.example.data.local.Difficulty
import com.example.data.local.NetTopic
import com.example.data.local.QuestionEntity
import com.example.data.local.QuestionType
import com.example.data.local.StudyTrack
import java.util.Locale
import kotlin.random.Random

/**
 * Generates mathematically verified, non-repeating questions offline for both
 * Networking and Computer Operator tracks.
 */
object ProceduralQuestionGenerator {

    fun generateUniqueQuestions(
        count: Int,
        topicFilter: String,
        difficultyFilter: String,
        examMode: String,
        existingPrompts: Set<String> = emptySet(),
        rng: Random = Random(System.nanoTime()),
        trackFilter: String = "ALL"
    ): List<QuestionEntity> {
        if (count <= 0) return emptyList()

        val generated = mutableListOf<QuestionEntity>()
        val seenPrompts = existingPrompts.toMutableSet()
        val candidateTopics = if (topicFilter == "ALL") {
            NetTopic.topicsForTrack(trackFilter).map { it.key }
        } else {
            listOf(topicFilter)
        }

        val timestamp = System.currentTimeMillis()
        var attempts = 0
        val maxAttempts = count * 12

        while (generated.size < count && attempts < maxAttempts) {
            attempts++
            val chosenTopic = candidateTopics[rng.nextInt(candidateTopics.size)]
            val chosenDifficulty = if (difficultyFilter == "ALL") {
                Difficulty.entries[rng.nextInt(Difficulty.entries.size)].key
            } else {
                difficultyFilter
            }
            val chosenType = resolveQuestionType(examMode, rng)
            val id = "gen_${chosenTopic.lowercase()}_${chosenType.lowercase()}_${timestamp}_${generated.size}_$attempts"

            val q = generateForTopic(
                id = id,
                topicKey = chosenTopic,
                difficultyKey = chosenDifficulty,
                questionTypeKey = chosenType,
                rng = rng
            )

            if (q.questionBn !in seenPrompts) {
                seenPrompts.add(q.questionBn)
                generated.add(q)
            }
        }
        return generated
    }

    fun generateIndexedQuestion(
        id: String,
        trackFilter: String,
        topicFilter: String,
        difficultyFilter: String,
        forcedTypeKey: String,
        seed: Long,
        index: Int
    ): QuestionEntity = generateIndexedQuestion(
        id = id,
        trackFilter = trackFilter,
        topicFilter = topicFilter,
        difficultyFilter = difficultyFilter,
        forcedTypeKey = forcedTypeKey,
        seed = seed,
        index = index.toLong()
    )

    fun generateIndexedQuestion(
        id: String,
        trackFilter: String,
        topicFilter: String,
        difficultyFilter: String,
        forcedTypeKey: String,
        seed: Long,
        index: Long
    ): QuestionEntity {
        val mixedSeed = seed xor ((index + 1L) * 0x9E3779B97F4A7C15uL.toLong()) xor forcedTypeKey.hashCode().toLong()
        val rng = Random(mixedSeed)
        val candidateTopics = if (topicFilter == "ALL") {
            NetTopic.topicsForTrack(trackFilter)
        } else {
            listOf(NetTopic.fromKey(topicFilter))
        }
        val chosenTopic = candidateTopics[rng.nextInt(candidateTopics.size)]
        val chosenDifficulty = if (difficultyFilter == "ALL") {
            Difficulty.entries[rng.nextInt(Difficulty.entries.size)].key
        } else {
            difficultyFilter
        }
        val resolvedType = when (forcedTypeKey.uppercase()) {
            "ALL", "MIXED" -> resolveQuestionType("MIXED", rng)
            QuestionType.WRITTEN.key -> if (rng.nextInt(4) == 0) QuestionType.CALCULATION.key else QuestionType.WRITTEN.key
            else -> forcedTypeKey
        }
        return generateForTopic(
            id = id,
            topicKey = chosenTopic.key,
            difficultyKey = chosenDifficulty,
            questionTypeKey = resolvedType,
            rng = rng
        )
    }

    private fun resolveQuestionType(examMode: String, rng: Random): String = when (examMode.uppercase()) {
        "MCQ" -> QuestionType.MCQ.key
        "WRITTEN" -> if (rng.nextBoolean()) QuestionType.WRITTEN.key else QuestionType.CALCULATION.key
        "VIVA" -> QuestionType.VIVA.key
        else -> when (rng.nextInt(4)) {
            0 -> QuestionType.MCQ.key
            1 -> QuestionType.WRITTEN.key
            2 -> QuestionType.VIVA.key
            else -> QuestionType.CALCULATION.key
        }
    }

    private fun generateForTopic(
        id: String,
        topicKey: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val topic = NetTopic.fromKey(topicKey)
        if (topic.track == StudyTrack.COMPUTER_OPERATOR) {
            return OperatorProceduralGenerator.generateForTopic(
                id = id,
                topic = topic,
                difficultyKey = difficultyKey,
                questionTypeKey = questionTypeKey,
                rng = rng
            )
        }
        return when (topic) {
            NetTopic.SUBNETTING -> generateSubnettingQuestion(id, difficultyKey, questionTypeKey, rng)
            NetTopic.TCP_IP -> generateTcpIpDelayOrHeaderQuestion(id, difficultyKey, questionTypeKey, rng)
            NetTopic.ROUTING -> generateRoutingQuestion(id, difficultyKey, questionTypeKey, rng)
            NetTopic.PROTOCOLS -> generateProtocolPortQuestion(id, difficultyKey, questionTypeKey, rng)
            NetTopic.PHYSICAL -> generatePhysicalPoEQuestion(id, difficultyKey, questionTypeKey, rng)
            NetTopic.OSI -> generateOsiQuestion(id, difficultyKey, questionTypeKey, rng)
            NetTopic.SWITCHING -> generateSwitchingQuestion(id, difficultyKey, questionTypeKey, rng)
            NetTopic.SECURITY -> generateSecurityQuestion(id, difficultyKey, questionTypeKey, rng)
            NetTopic.CLOUD_SDN -> generateCloudSdnQuestion(id, difficultyKey, questionTypeKey, rng)
            NetTopic.CLI_TOOLS -> generateCliToolsQuestion(id, difficultyKey, questionTypeKey, rng)
            else -> generateSubnettingQuestion(id, difficultyKey, questionTypeKey, rng)
        }
    }

    private fun randomPrivateIp(rng: Random): String {
        return when (rng.nextInt(3)) {
            0 -> "192.168.${rng.nextInt(1, 254)}.${rng.nextInt(1, 254)}"
            1 -> "172.${rng.nextInt(16, 32)}.${rng.nextInt(1, 254)}.${rng.nextInt(1, 254)}"
            else -> "10.${rng.nextInt(1, 254)}.${rng.nextInt(1, 254)}.${rng.nextInt(1, 254)}"
        }
    }

    private fun generateSubnettingQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val prefixRange = when (difficultyKey) {
            Difficulty.EASY.key -> listOf(24, 25, 26, 27, 28, 30)
            Difficulty.MEDIUM.key -> listOf(19, 20, 21, 22, 23, 25, 26, 27, 28, 29)
            else -> listOf(17, 18, 19, 20, 21, 22, 27, 28, 29, 30)
        }
        val prefix = prefixRange[rng.nextInt(prefixRange.size)]
        val ip = randomPrivateIp(rng)
        val res = SubnetCalculator.calculate(ip, prefix)

        return when (rng.nextInt(4)) {
            0 -> {
                val qPrompt = "$ip/$prefix অ্যাড্রেসটির Network Address এবং Broadcast Address কত?"
                val ans = "Network Address: ${res.networkAddress}, Broadcast Address: ${res.broadcastAddress} (Mask: ${res.subnetMask}, Usable Hosts: ${res.usableHosts})।"
                val alt1 = SubnetCalculator.calculate(ip, (prefix - 1).coerceAtLeast(8))
                val alt2 = SubnetCalculator.calculate(ip, (prefix + 1).coerceAtMost(30))
                val options = buildUniqueOptions(
                    correct = "${res.networkAddress} এবং ${res.broadcastAddress}",
                    distractors = listOf(
                        "${res.firstUsableHost} এবং ${res.lastUsableHost}",
                        "${alt1.networkAddress} এবং ${alt1.broadcastAddress}",
                        "${alt2.networkAddress} এবং ${alt2.broadcastAddress}",
                        "${res.networkAddress} এবং ${res.lastUsableHost}"
                    ),
                    rng = rng
                )
                QuestionEntity(
                    id = id,
                    topic = NetTopic.SUBNETTING.key,
                    questionType = questionTypeKey,
                    difficulty = difficultyKey,
                    questionBn = qPrompt,
                    answerBn = ans,
                    explanationBn = "CIDR /$prefix এর ব্লক সাইজ ও বিট মাস্ক ${res.subnetMask} ব্যবহার করে IP-এর হোস্ট বিট সব 0 করলে Network (${res.networkAddress}) এবং সব 1 করলে Broadcast (${res.broadcastAddress}) পাওয়া যায়।",
                    englishFormulaOrCli = "Mask=${res.subnetMask} | Net=${res.networkAddress} | Bcast=${res.broadcastAddress} | Hosts=2^(32-$prefix)-2=${res.usableHosts}",
                    mcqOptionsJoined = options.first.joinToString("||"),
                    correctOptionIndex = options.second,
                    keywordsEnOrBn = "${res.networkAddress},${res.broadcastAddress}",
                    tags = "Auto-Generated,Subnetting,CIDR,IPv4",
                    version = 100
                )
            }
            1 -> {
                val qPrompt = "$ip/$prefix নেটওয়ার্কে মোট কতটি ব্যবহারযোগ্য হোস্ট (Usable Hosts) এবং প্রথম-শেষ হোস্ট IP কত?"
                val ans = "মোট Usable Hosts = ${res.usableHosts}টি; প্রথম হোস্ট: ${res.firstUsableHost} এবং শেষ হোস্ট: ${res.lastUsableHost}।"
                val options = buildUniqueOptions(
                    correct = "${res.usableHosts}টি (${res.firstUsableHost} – ${res.lastUsableHost})",
                    distractors = listOf(
                        "${res.totalAddresses}টি (${res.networkAddress} – ${res.broadcastAddress})",
                        "${(res.usableHosts / 2).coerceAtLeast(2)}টি (${res.firstUsableHost} – ${res.broadcastAddress})",
                        "${res.usableHosts * 2 + 2}টি (${res.networkAddress} – ${res.lastUsableHost})"
                    ),
                    rng = rng
                )
                QuestionEntity(
                    id = id,
                    topic = NetTopic.SUBNETTING.key,
                    questionType = questionTypeKey,
                    difficulty = difficultyKey,
                    questionBn = qPrompt,
                    answerBn = ans,
                    explanationBn = "Network (${res.networkAddress}) ও Broadcast (${res.broadcastAddress}) বাদ দিয়ে 2^(32-$prefix) - 2 = ${res.usableHosts}টি হোস্ট IP পাওয়া যায়।",
                    englishFormulaOrCli = "Usable = 2^(32-$prefix) - 2 = ${res.usableHosts} | Range: ${res.firstUsableHost} - ${res.lastUsableHost}",
                    mcqOptionsJoined = options.first.joinToString("||"),
                    correctOptionIndex = options.second,
                    keywordsEnOrBn = "${res.usableHosts},${res.firstUsableHost},${res.lastUsableHost}",
                    tags = "Auto-Generated,Usable Hosts,Subnetting",
                    version = 100
                )
            }
            2 -> {
                val qPrompt = "OSPF বা ACL কনফিগারেশনের জন্য $ip/$prefix-এর Subnet Mask ও Wildcard Mask কত?"
                val ans = "Subnet Mask: ${res.subnetMask} এবং Wildcard Mask: ${res.wildcardMask}।"
                val options = buildUniqueOptions(
                    correct = "Mask ${res.subnetMask} | Wildcard ${res.wildcardMask}",
                    distractors = listOf(
                        "Mask ${res.wildcardMask} | Wildcard ${res.subnetMask}",
                        "Mask 255.255.255.0 | Wildcard 0.0.0.255",
                        "Mask ${res.subnetMask} | Wildcard 0.0.0.1"
                    ),
                    rng = rng
                )
                QuestionEntity(
                    id = id,
                    topic = NetTopic.SUBNETTING.key,
                    questionType = questionTypeKey,
                    difficulty = difficultyKey,
                    questionBn = qPrompt,
                    answerBn = ans,
                    explanationBn = "255.255.255.255 থেকে Subnet Mask (${res.subnetMask}) বিয়োগ করলে Wildcard Mask (${res.wildcardMask}) পাওয়া যায়।",
                    englishFormulaOrCli = "Wildcard = 255.255.255.255 - ${res.subnetMask} = ${res.wildcardMask} | OSPF: network ${res.networkAddress} ${res.wildcardMask} area 0",
                    mcqOptionsJoined = options.first.joinToString("||"),
                    correctOptionIndex = options.second,
                    keywordsEnOrBn = "${res.subnetMask},${res.wildcardMask}",
                    tags = "Auto-Generated,Wildcard,OSPF,ACL",
                    version = 100
                )
            }
            else -> {
                val requiredHosts = rng.nextInt(5, 950)
                var chosenP = 30
                for (p in 30 downTo 20) {
                    val usable = (1L shl (32 - p)) - 2L
                    if (usable >= requiredHosts) {
                        chosenP = p
                        break
                    }
                }
                val branchNet = "192.168.${rng.nextInt(1, 200)}.0"
                val sized = SubnetCalculator.calculate(branchNet, chosenP)
                val qPrompt = "VLSM ডিজাইনে ($branchNet) ব্রাঞ্চ অফিসে কমপক্ষে $requiredHosts টি হোস্টের জন্য সবচেয়ে উপযুক্ত CIDR প্রিফিক্স ও Subnet Mask কোনটি?"
                val ans = "সর্বোত্তম প্রিফিক্স /$chosenP (Subnet Mask: ${sized.subnetMask}), যেখানে মোট ${sized.usableHosts}টি ব্যবহারযোগ্য হোস্ট পাওয়া যায়।"
                val wrongSmall = SubnetCalculator.calculate(branchNet, (chosenP + 1).coerceAtMost(30))
                val wrongBig = SubnetCalculator.calculate(branchNet, (chosenP - 2).coerceAtLeast(16))
                val options = buildUniqueOptions(
                    correct = "/$chosenP (${sized.subnetMask}) — ${sized.usableHosts}টি হোস্ট",
                    distractors = listOf(
                        "/${chosenP + 1} (${wrongSmall.subnetMask}) — ${wrongSmall.usableHosts}টি হোস্ট",
                        "/${chosenP - 2} (${wrongBig.subnetMask}) — ${wrongBig.usableHosts}টি হোস্ট",
                        "/30 (255.255.255.252) — 2টি হোস্ট"
                    ),
                    rng = rng
                )
                QuestionEntity(
                    id = id,
                    topic = NetTopic.SUBNETTING.key,
                    questionType = questionTypeKey,
                    difficulty = difficultyKey,
                    questionBn = qPrompt,
                    answerBn = ans,
                    explanationBn = "$requiredHosts টি হোস্টের জন্য 2^h - 2 >= $requiredHosts শর্ত পূরণকারী সর্বনিম্ন হোস্ট বিট h = ${32 - chosenP}, তাই প্রিফিক্স = 32 - ${32 - chosenP} = /$chosenP।",
                    englishFormulaOrCli = "2^h - 2 >= $requiredHosts => h=${32 - chosenP} => Prefix=/$chosenP (${sized.subnetMask})",
                    mcqOptionsJoined = options.first.joinToString("||"),
                    correctOptionIndex = options.second,
                    keywordsEnOrBn = "/$chosenP,${sized.subnetMask},${sized.usableHosts}",
                    tags = "Auto-Generated,VLSM,Subnetting",
                    version = 100
                )
            }
        }
    }

    private fun generateTcpIpDelayOrHeaderQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val pkt = rng.nextInt(128, 9000)
        val bw = rng.nextInt(1, 1000)
        val dist = rng.nextInt(5, 4000)
        val res = SubnetCalculator.calculateDelay(pkt.toDouble(), bw.toDouble(), dist.toDouble())
        val transStr = String.format(Locale.US, "%.3f ms", res.transmissionMs)
        val propStr = String.format(Locale.US, "%.3f ms", res.propagationMs)
        val totalStr = String.format(Locale.US, "%.3f ms", res.totalMs)

        val qPrompt = "$pkt Bytes-এর একটি প্যাকেট $bw Mbps লিংকে $dist km ফাইবার অপটিক দূরত্ব (বেগ 2×10^8 m/s) অতিক্রম করলে Transmission Delay এবং Total Delay কত?"
        val ans = "Transmission Delay = $transStr, Propagation Delay = $propStr এবং Total Delay = $totalStr।"
        val options = buildUniqueOptions(
            correct = "Tx: $transStr, Total: $totalStr",
            distractors = listOf(
                "Tx: ${String.format(Locale.US, "%.3f ms", res.transmissionMs / 8.0)}, Total: ${String.format(Locale.US, "%.3f ms", res.totalMs / 4.0)}",
                "Tx: $propStr, Total: ${String.format(Locale.US, "%.3f ms", res.totalMs * 2.0)}",
                "Tx: ${String.format(Locale.US, "%.3f ms", res.transmissionMs * 2.0)}, Total: ${String.format(Locale.US, "%.3f ms", res.totalMs + 5.0)}"
            ),
            rng = rng
        )
        return QuestionEntity(
            id = id,
            topic = NetTopic.TCP_IP.key,
            questionType = questionTypeKey,
            difficulty = difficultyKey,
            questionBn = qPrompt,
            answerBn = ans,
            explanationBn = "Transmission Delay = (Packet Bytes × 8) / Bandwidth (bps) এবং Propagation Delay = Distance (m) / 2×10^8 m/s; দুটোর যোগফলই মোট লেটেন্সি।",
            englishFormulaOrCli = "Tx=($pkt*8)/(${bw}e6)=$transStr | Prop=(${dist}e3)/(2e8)=$propStr | Total=$totalStr",
            mcqOptionsJoined = options.first.joinToString("||"),
            correctOptionIndex = options.second,
            keywordsEnOrBn = "$transStr,$totalStr,transmission,propagation",
            tags = "Auto-Generated,Delay,Bandwidth,TCP/IP",
            version = 100
        )
    }

    private fun generateRoutingQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        return if (rng.nextBoolean()) {
            data class AdProto(val name: String, val ad: Int)
            val protos = listOf(
                AdProto("Directly Connected", 0),
                AdProto("Static Route", 1),
                AdProto("eBGP", 20),
                AdProto("EIGRP", 90),
                AdProto("OSPF", 110),
                AdProto("IS-IS", 115),
                AdProto("RIP", 120),
                AdProto("iBGP", 200)
            )
            val picked = protos.shuffled(rng).take(3)
            val winner = picked.minBy { it.ad }
            val prefixStr = "${rng.nextInt(10, 172)}.${rng.nextInt(1, 250)}.${rng.nextInt(1, 250)}.0/24"
            val qPrompt = "একই প্রিফিক্স $prefixStr এর জন্য রাউটারে ${picked[0].name} (AD=${picked[0].ad}), ${picked[1].name} (AD=${picked[1].ad}) এবং ${picked[2].name} (AD=${picked[2].ad}) রুট আছে। রাউটার কোন রুটটি রাউটিং টেবিলে ইনস্টল করবে?"
            val ans = "${winner.name} রুটটি নির্বাচিত হবে, কারণ এর Administrative Distance (${winner.ad}) সবচেয়ে কম।"
            val options = buildUniqueOptions(
                correct = "${winner.name} (AD ${winner.ad})",
                distractors = picked.filter { it != winner }.map { "${it.name} (AD ${it.ad})" } + listOf("সবগুলো একসাথে সমানভাবে চলবে"),
                rng = rng
            )
            QuestionEntity(
                id = id,
                topic = NetTopic.ROUTING.key,
                questionType = questionTypeKey,
                difficulty = difficultyKey,
                questionBn = qPrompt,
                answerBn = ans,
                explanationBn = "একই প্রিফিক্স ও একই প্রিফিক্স লেংথ হলে রাউটার সবচেয়ে কম Administrative Distance (AD) মানের প্রোটোকলকে বিশ্বাসযোগ্য ধরে।",
                englishFormulaOrCli = "Lowest AD wins: Connected(0) < Static(1) < eBGP(20) < EIGRP(90) < OSPF(110) < RIP(120)",
                mcqOptionsJoined = options.first.joinToString("||"),
                correctOptionIndex = options.second,
                keywordsEnOrBn = "${winner.name.lowercase()},${winner.ad},administrative distance",
                tags = "Auto-Generated,Routing,AD,OSPF,BGP",
                version = 100
            )
        } else {
            val refBwMbps = listOf(100, 1000, 10000, 100000)[rng.nextInt(4)]
            val linkBwMbps = listOf(5, 10, 20, 50, 100, 500, 1000).filter { it <= refBwMbps }.random(rng)
            val cost = (refBwMbps / linkBwMbps).coerceAtLeast(1)
            val qPrompt = "OSPF Reference Bandwidth যদি $refBwMbps Mbps সেট করা থাকে, তবে একটি $linkBwMbps Mbps লিংকের OSPF Cost কত হবে?"
            val ans = "OSPF Cost = $cost (সূত্র: Reference Bandwidth / Interface Bandwidth = $refBwMbps / $linkBwMbps)।"
            val options = buildUniqueOptions(
                correct = "$cost",
                distractors = listOf("${cost * 10}", "${cost + 5}", "${(linkBwMbps / 5).coerceAtLeast(2)}"),
                rng = rng
            )
            QuestionEntity(
                id = id,
                topic = NetTopic.ROUTING.key,
                questionType = questionTypeKey,
                difficulty = difficultyKey,
                questionBn = qPrompt,
                answerBn = ans,
                explanationBn = "গিগাবিট বা 10G লিংকের পার্থক্য বোঝাতে `auto-cost reference-bandwidth` বাড়ানো হয়; OSPF সর্বনিম্ন মোট Cost-এর পথ বেছে নেয়।",
                englishFormulaOrCli = "OSPF Cost = $refBwMbps Mbps / $linkBwMbps Mbps = $cost | auto-cost reference-bandwidth $refBwMbps",
                mcqOptionsJoined = options.first.joinToString("||"),
                correctOptionIndex = options.second,
                keywordsEnOrBn = "$cost,reference,bandwidth,ospf",
                tags = "Auto-Generated,OSPF,Cost,Routing",
                version = 100
            )
        }
    }

    private fun generateProtocolPortQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        data class ServicePort(val service: String, val port: String, val transport: String, val roleBn: String)
        val services = listOf(
            ServicePort("SSH", "22", "TCP", "নিরাপদ রিমোট CLI লগইন ও টানেলিং"),
            ServicePort("DNS", "53", "UDP/TCP", "ডোমেইন নাম থেকে IP রেজল্যুশন ও জোন ট্রান্সফার"),
            ServicePort("DHCP", "67/68", "UDP", "ডিভাইসকে স্বয়ংক্রিয়ভাবে IP, Mask ও Gateway প্রদান"),
            ServicePort("HTTPS", "443", "TCP", "TLS এনক্রিপ্টেড নিরাপদ ওয়েব কমিউনিকেশন"),
            ServicePort("SNMP", "161/162", "UDP", "রাউটার-সুইচ মনিটরিং ও ট্র্যাপ অ্যালার্ট"),
            ServicePort("BGP", "179", "TCP", "ইন্টারনেট Autonomous System-গুলোর মধ্যে রাউটিং এক্সচেঞ্জ"),
            ServicePort("NTP", "123", "UDP", "নেটওয়ার্ক ডিভাইস ও লগের সময় সিঙ্ক করা"),
            ServicePort("RDP", "3389", "TCP/UDP", "উইন্ডোজ গ্রাফিক্যাল রিমোট ডেস্কটপ সংযোগ"),
            ServicePort("Syslog", "514", "UDP", "সেন্ট্রাল লগ সার্ভারে নেটওয়ার্ক ইভেন্ট লগ পাঠানো"),
            ServicePort("TFTP", "69", "UDP", "ছোট কনফিগ বা IOS ইমেজ দ্রুত ট্রান্সফার")
        )
        val picked = services[rng.nextInt(services.size)]
        val others = services.filter { it != picked }.shuffled(rng).take(3)
        val zoneNo = rng.nextInt(10, 999)
        val qPrompt = "ফায়ারওয়াল পলিসি #$zoneNo-এ '${picked.service}' (${picked.roleBn}) ট্রাফিক অনুমতি দিতে কোন পোর্ট ও ট্রান্সপোর্ট প্রোটোকল Allow করতে হবে?"
        val ans = "Port ${picked.port} (${picked.transport}) অনুমতি দিতে হবে; ${picked.service} ${picked.roleBn}-এর জন্য ব্যবহৃত হয়।"
        val options = buildUniqueOptions(
            correct = "Port ${picked.port} (${picked.transport})",
            distractors = others.map { "Port ${it.port} (${it.transport})" },
            rng = rng
        )
        return QuestionEntity(
            id = id,
            topic = NetTopic.PROTOCOLS.key,
            questionType = questionTypeKey,
            difficulty = difficultyKey,
            questionBn = qPrompt,
            answerBn = ans,
            explanationBn = "ফায়ারওয়াল ACL ও প্যাকেট ক্যাপচার (`tcpdump`) বিশ্লেষণে ${picked.service}-এর জন্য Port ${picked.port} (${picked.transport}) মনে রাখা খুবই জরুরি।",
            englishFormulaOrCli = "${picked.service}: Port ${picked.port} (${picked.transport})",
            mcqOptionsJoined = options.first.joinToString("||"),
            correctOptionIndex = options.second,
            keywordsEnOrBn = "${picked.port},${picked.transport.lowercase()},${picked.service.lowercase()}",
            tags = "Auto-Generated,Ports,Protocols,Firewall",
            version = 100
        )
    }

    private fun generatePhysicalPoEQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val deviceCount = rng.nextInt(2, 48)
        val perDeviceWatts = rng.nextInt(5, 29)
        val totalWatts = deviceCount * perDeviceWatts
        val stdNeeded = if (perDeviceWatts <= 15) "IEEE 802.3af (PoE)" else "IEEE 802.3at (PoE+)"

        val qPrompt = "একটি অফিসে $deviceCount টি IP ক্যামেরা/অ্যাক্সেস পয়েন্টের প্রতিটিতে $perDeviceWatts W PoE পাওয়ার লাগে। সুইচের ন্যূনতম PoE পাওয়ার বাজেট ও স্ট্যান্ডার্ড কী হতে হবে?"
        val ans = "মোট PoE বাজেট কমপক্ষে $totalWatts W এবং পোর্ট স্ট্যান্ডার্ড $stdNeeded হতে হবে।"
        val options = buildUniqueOptions(
            correct = "$totalWatts W ($stdNeeded)",
            distractors = listOf(
                "${(totalWatts / 2).coerceAtLeast(10)} W (IEEE 802.1Q)",
                "${totalWatts + 180} W (IEEE 802.11ax)",
                "${deviceCount + perDeviceWatts} W (IEEE 802.3u)"
            ),
            rng = rng
        )
        return QuestionEntity(
            id = id,
            topic = NetTopic.PHYSICAL.key,
            questionType = questionTypeKey,
            difficulty = difficultyKey,
            questionBn = qPrompt,
            answerBn = ans,
            explanationBn = "মোট PoE বাজেট = ডিভাইস সংখ্যা × প্রতি ডিভাইস ওয়াট; ১৫.৪W-এর বেশি হলে PoE+ (802.3at) পোর্ট বাধ্যতামূলক।",
            englishFormulaOrCli = "Total PoE Budget = $deviceCount x ${perDeviceWatts}W = ${totalWatts}W | $stdNeeded",
            mcqOptionsJoined = options.first.joinToString("||"),
            correctOptionIndex = options.second,
            keywordsEnOrBn = "$totalWatts,802.3,${if (perDeviceWatts <= 15) "af" else "at"}",
            tags = "Auto-Generated,PoE,Physical,Switching",
            version = 100
        )
    }

    private fun generateOsiQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        data class OsiLayerFact(val num: Int, val name: String, val pdu: String, val deviceOrProto: String)
        val layers = listOf(
            OsiLayerFact(1, "Physical Layer", "Bits", "Hub, Repeater, Cat6, Fiber"),
            OsiLayerFact(2, "Data Link Layer", "Frame", "Switch, MAC Address, VLAN, ARP"),
            OsiLayerFact(3, "Network Layer", "Packet", "Router, IPv4/IPv6, ICMP, OSPF"),
            OsiLayerFact(4, "Transport Layer", "Segment / Datagram", "TCP, UDP, Port Numbers"),
            OsiLayerFact(5, "Session Layer", "Data", "RPC, NetBIOS, Session Control"),
            OsiLayerFact(6, "Presentation Layer", "Data", "TLS Encryption, Compression, JPEG"),
            OsiLayerFact(7, "Application Layer", "Data", "HTTP, DNS, SMTP, SSH")
        )
        val picked = layers[rng.nextInt(layers.size)]
        val others = layers.filter { it != picked }.shuffled(rng).take(3)
        val nodeTag = rng.nextInt(1, 500)
        val qPrompt = "প্যাকেট ট্রেসিং #$nodeTag অনুযায়ী OSI মডেলের Layer ${picked.num} (${picked.name})-এর ডেটা ইউনিট (PDU) এবং প্রধান উপাদান কোনগুলো?"
        val ans = "Layer ${picked.num} (${picked.name})-এর PDU হলো '${picked.pdu}' এবং এটি '${picked.deviceOrProto}' নিয়ে কাজ করে।"
        val options = buildUniqueOptions(
            correct = "PDU: ${picked.pdu} (${picked.deviceOrProto})",
            distractors = others.map { "PDU: ${it.pdu} (${it.deviceOrProto})" },
            rng = rng
        )
        return QuestionEntity(
            id = id,
            topic = NetTopic.OSI.key,
            questionType = questionTypeKey,
            difficulty = difficultyKey,
            questionBn = qPrompt,
            answerBn = ans,
            explanationBn = "OSI-এর প্রতিটি লেয়ারে ডেটা এনক্যাপসুলেশনের নাম বদলায়: L7-L5 Data -> L4 Segment -> L3 Packet -> L2 Frame -> L1 Bits।",
            englishFormulaOrCli = "OSI L${picked.num}: ${picked.name} | PDU=${picked.pdu} | ${picked.deviceOrProto}",
            mcqOptionsJoined = options.first.joinToString("||"),
            correctOptionIndex = options.second,
            keywordsEnOrBn = "${picked.pdu.lowercase()},${picked.name.lowercase()}",
            tags = "Auto-Generated,OSI,PDU,Layers",
            version = 100
        )
    }

    private fun generateSwitchingQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val vlanId = rng.nextInt(10, 4000)
        val dept = listOf("HR", "Finance", "Engineering", "Guest Wi-Fi", "VoIP")[rng.nextInt(5)]
        val iface = "GigabitEthernet${rng.nextInt(0, 3)}/${rng.nextInt(1, 48)}"

        return if (rng.nextBoolean()) {
            val qPrompt = "সুইচের $iface পোর্টে '$dept' ইউজার পিসি যুক্ত আছে, যাকে VLAN $vlanId-এ রাখতে হবে। সঠিক পোর্ট মোড ও কমান্ড কোনটি?"
            val ans = "পোর্টটিকে Access Mode-এ সেট করে VLAN $vlanId অ্যাসাইন করতে হবে (`switchport mode access`, `switchport access vlan $vlanId`)।"
            val options = buildUniqueOptions(
                correct = "switchport mode access + switchport access vlan $vlanId",
                distractors = listOf(
                    "switchport mode trunk + vlan $vlanId",
                    "spanning-tree root primary vlan $vlanId",
                    "no switchport + ip address vlan $vlanId"
                ),
                rng = rng
            )
            QuestionEntity(
                id = id,
                topic = NetTopic.SWITCHING.key,
                questionType = questionTypeKey,
                difficulty = difficultyKey,
                questionBn = qPrompt,
                answerBn = ans,
                explanationBn = "এন্ড-ইউজার ডিভাইসের পোর্টে Access Mode এবং দুই সুইচ বা সুইচ-রাউটারের মাঝে 802.1Q Trunk Mode ব্যবহৃত হয়।",
                englishFormulaOrCli = "int $iface | switchport mode access | switchport access vlan $vlanId | spanning-tree portfast",
                mcqOptionsJoined = options.first.joinToString("||"),
                correctOptionIndex = options.second,
                keywordsEnOrBn = "access,$vlanId,switchport",
                tags = "Auto-Generated,VLAN,Switching,Cisco",
                version = 100
            )
        } else {
            val prio = listOf(4096, 8192, 16384, 24576)[rng.nextInt(4)]
            val qPrompt = "STP (Spanning Tree Protocol)-এ একটি সুইচকে VLAN $vlanId-এর Root Bridge বানাতে এর Bridge Priority কত সেট করা ভালো (ডিফল্ট 32768)?"
            val ans = "সর্বনিম্ন Bridge Priority জেতে; তাই ডিফল্ট 32768-এর চেয়ে কম (যেমন $prio, যা 4096-এর গুণিতক) সেট করলে সুইচটি Root Bridge হবে।"
            val options = buildUniqueOptions(
                correct = "32768-এর কম, যেমন $prio (4096-এর গুণিতক)",
                distractors = listOf(
                    "65535 (সর্বোচ্চ মান)",
                    "32769 (ডিফল্টের চেয়ে বেশি)",
                    "সব পোর্ট Blocking স্টেটে রাখা"
                ),
                rng = rng
            )
            QuestionEntity(
                id = id,
                topic = NetTopic.SWITCHING.key,
                questionType = questionTypeKey,
                difficulty = difficultyKey,
                questionBn = qPrompt,
                answerBn = ans,
                explanationBn = "STP Root Bridge নির্বাচনে প্রথমে সর্বনিম্ন Bridge Priority এবং টাই হলে সর্বনিম্ন MAC Address দেখা হয়।",
                englishFormulaOrCli = "spanning-tree vlan $vlanId priority $prio (or: spanning-tree vlan $vlanId root primary)",
                mcqOptionsJoined = options.first.joinToString("||"),
                correctOptionIndex = options.second,
                keywordsEnOrBn = "priority,$prio,root bridge,4096",
                tags = "Auto-Generated,STP,Root Bridge,Switching",
                version = 100
            )
        }
    }

    private fun generateSecurityQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val blockIp = "192.168.${rng.nextInt(1, 250)}.0"
        val port = listOf(443, 22, 3389, 8080)[rng.nextInt(4)]
        val qPrompt = "একটি Extended ACL-এ $blockIp/24 সাবনেট থেকে শুধু Port $port ট্রাফিক ব্লক করে বাকি সব ট্রাফিক অনুমোদন করতে কোন নিয়ম অনুসরণ করতে হবে?"
        val ans = "প্রথমে `deny tcp $blockIp 0.0.0.255 any eq $port` এবং পরে `permit ip any any` দিতে হবে, কারণ ACL-এর শেষে অদৃশ্য Implicit Deny থাকে।"
        val options = buildUniqueOptions(
            correct = "আগে deny tcp ... eq $port, তারপর permit ip any any",
            distractors = listOf(
                "আগে permit ip any any, তারপর deny tcp ... eq $port",
                "শুধু deny tcp ... eq $port দিলেই বাকি সব অটো পাস হবে",
                "Standard ACL দিয়ে Port $port ব্লক করা"
            ),
            rng = rng
        )
        return QuestionEntity(
            id = id,
            topic = NetTopic.SECURITY.key,
            questionType = questionTypeKey,
            difficulty = difficultyKey,
            questionBn = qPrompt,
            answerBn = ans,
            explanationBn = "ACL উপর থেকে নিচে ক্রমানুসারে ম্যাচ হয় এবং পোর্ট নম্বর ফিল্টার করতে অবশ্যই Extended ACL লাগে।",
            englishFormulaOrCli = "access-list 101 deny tcp $blockIp 0.0.0.255 any eq $port | access-list 101 permit ip any any",
            mcqOptionsJoined = options.first.joinToString("||"),
            correctOptionIndex = options.second,
            keywordsEnOrBn = "deny,permit,$port,implicit deny,extended",
            tags = "Auto-Generated,ACL,Firewall,Security",
            version = 100
        )
    }

    private fun generateCloudSdnQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val serverCount = rng.nextInt(3, 12)
        val scenarios = listOf(
            Triple(
                "$serverCount টি ক্লাউড ওয়েব সার্ভারের সামনে একটি Reverse Proxy / Load Balancer বসানো হয়েছে। একটি সার্ভার ডাউন হলে ট্রাফিক কীভাবে নিয়ন্ত্রিত হয়?",
                "Load Balancer-এর Health Check ব্যর্থ হওয়ামাত্র ডাউন সার্ভারটিকে রোটেশন থেকে সরিয়ে বাকি ${serverCount - 1}টি সুস্থ সার্ভারে ট্রাফিক পাঠায়।",
                "Health Check (HTTP 200 / TCP) -> Failover to Healthy Backend Pool | Round-Robin / Least-Connections"
            ),
            Triple(
                "SDN আর্কিটেকচারে প্রথাগত সুইচ-রাউটারের তুলনায় Control Plane ও Data Plane কীভাবে আলাদা করা হয়?",
                "SDN-এ কেন্দ্রীয় SDN Controller Control Plane (রাউটিং সিদ্ধান্ত) পরিচালনা করে এবং OpenFlow/API দিয়ে সুইচের Data Plane-এ Flow Table পাঠায়।",
                "Control Plane (Central SDN Controller) -> Southbound API (OpenFlow/NETCONF) -> Data Plane"
            ),
            Triple(
                "উচ্চ-ঘনত্বের অফিসে 2.4 GHz Wi-Fi অ্যাক্সেস পয়েন্টগুলো বসানোর সময় একে অপরের সাথে ইন্টারফেরেন্স এড়াতে কোন ৩টি চ্যানেল ব্যবহার করা হয়?",
                "2.4 GHz ব্যান্ডে চ্যানেল ১, ৬ এবং ১১ একে অপরের সাথে ওভারল্যাপ করে না (Non-overlapping channels)।",
                "2.4 GHz Non-Overlapping Channels: 1, 6, 11 (20 MHz width)"
            )
        )
        val picked = scenarios[rng.nextInt(scenarios.size)]
        val others = scenarios.filter { it != picked }.map { it.second } + listOf("সব ট্রাফিক Broadcast ডোমেইনে ফ্লাড করে দেওয়া হয়")
        val options = buildUniqueOptions(picked.second, others, rng)
        return QuestionEntity(
            id = id,
            topic = NetTopic.CLOUD_SDN.key,
            questionType = questionTypeKey,
            difficulty = difficultyKey,
            questionBn = picked.first,
            answerBn = picked.second,
            explanationBn = "ক্লাউড, ওয়্যারলেস ও SDN ইন্টারভিউয়ে হাই-অ্যাভেইলেবিলিটি ও সেন্ট্রালাইজড অটোমেশন সবচেয়ে বেশি জানতে চাওয়া হয়।",
            englishFormulaOrCli = picked.third,
            mcqOptionsJoined = options.first.joinToString("||"),
            correctOptionIndex = options.second,
            keywordsEnOrBn = "health check,control plane,1,6,11,sdn,load balancer",
            tags = "Auto-Generated,SDN,Cloud,Wi-Fi",
            version = 100
        )
    }

    private fun generateCliToolsQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val sub = rng.nextInt(1, 500)
        val targetDomain = listOf("api$sub.example.com", "portal$sub.company.net", "mail$sub.campus.edu")[rng.nextInt(3)]
        val targetPort = listOf(443, 22, 5432, 8080, 3306, 6379)[rng.nextInt(6)]
        val scenarios = listOf(
            Triple(
                "$targetDomain-এর DNS রেকর্ড ও IP ম্যাপিং ঠিক আছে কি না Linux/Windows টার্মিনাল থেকে কীভাবে দ্রুত যাচাই করবেন?",
                "`nslookup $targetDomain` বা `dig $targetDomain` কমান্ড ব্যবহার করে A/CNAME/MX রেকর্ড ও কোন DNS সার্ভার থেকে উত্তর আসছে তা দেখা যায়।",
                "dig $targetDomain +short | nslookup $targetDomain"
            ),
            Triple(
                "একটি সার্ভারে Port $targetPort-এ কোনো সার্ভিস লিসেন করছে কি না তা Linux-এ আধুনিক কোন কমান্ডে দেখা যায়?",
                "`ss -tulnp | grep $targetPort` কমান্ড দিয়ে TCP/UDP লিসেনিং পোর্ট এবং প্রসেস আইডি (PID) দ্রুত দেখা যায়।",
                "ss -tulnp | grep $targetPort (or: netstat -tulnp)"
            ),
            Triple(
                "একটি রিমোট সার্ভারে পৌঁছানোর পথে কোন রাউটার হপে প্যাকেট ড্রপ বা হাই লেটেন্সি হচ্ছে তা রিয়েল-টাইমে দেখতে কোন টুল ব্যবহার করবেন?",
                "`mtr` (My Traceroute) বা `traceroute` কমান্ড প্রতিটি হপের প্যাকেট লস ও RTT লেটেন্সি রিয়েল-টাইমে দেখায়।",
                "mtr -rw $targetDomain | traceroute $targetDomain"
            )
        )
        val picked = scenarios[rng.nextInt(scenarios.size)]
        val others = scenarios.filter { it != picked }.map { it.second } + listOf("arp -d * দিয়ে পুরো নেটওয়ার্ক রিসেট করতে হবে")
        val options = buildUniqueOptions(picked.second, others, rng)
        return QuestionEntity(
            id = id,
            topic = NetTopic.CLI_TOOLS.key,
            questionType = questionTypeKey,
            difficulty = difficultyKey,
            questionBn = picked.first,
            answerBn = picked.second,
            explanationBn = "সঠিক CLI টুল নির্বাচন করতে পারলে ট্রাবলশুটিংয়ের সময় অর্ধেক কমে যায়।",
            englishFormulaOrCli = picked.third,
            mcqOptionsJoined = options.first.joinToString("||"),
            correctOptionIndex = options.second,
            keywordsEnOrBn = "dig,nslookup,ss,mtr,traceroute,$targetPort",
            tags = "Auto-Generated,CLI,Troubleshooting,Linux",
            version = 100
        )
    }

    private fun buildUniqueOptions(
        correct: String,
        distractors: List<String>,
        rng: Random
    ): Pair<List<String>, Int> {
        val uniqueDistractors = distractors.filter { it != correct && it.isNotBlank() }.distinct().take(3)
        val all = (listOf(correct) + uniqueDistractors).shuffled(rng)
        return all to all.indexOf(correct).coerceAtLeast(0)
    }
}
