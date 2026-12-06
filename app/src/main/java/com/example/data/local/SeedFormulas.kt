package com.example.data.local

object SeedFormulas {
    val items: List<FormulaEntity> = listOf(
        FormulaEntity(
            id = "f_sub_01",
            topic = NetTopic.SUBNETTING.key,
            titleBn = "ব্যবহারযোগ্য হোস্ট সংখ্যা (Usable Hosts per Subnet)",
            formulaEn = "Usable Hosts = 2^h - 2   (where h = 32 - Prefix)",
            exampleEn = "For /26: h = 32 - 26 = 6 => 2^6 - 2 = 62 Hosts",
            explanationBn = "প্রতিটি সাবনেটে প্রথম IP (Network ID) ও শেষ IP (Broadcast Address) বাদ দিয়ে ব্যবহারযোগ্য হোস্ট IP পাওয়া যায়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_sub_02",
            topic = NetTopic.SUBNETTING.key,
            titleBn = "সাবনেট সংখ্যা নির্ণয় (Number of Subnets)",
            formulaEn = "Number of Subnets = 2^s   (where s = borrowed network bits)",
            exampleEn = "From /24 to /27: s = 27 - 24 = 3 => 2^3 = 8 Subnets",
            explanationBn = "মূল নেটওয়ার্ক থেকে যতগুলো হোস্ট বিট ধার (borrow) নেওয়া হয়, তার ২-এর ঘাতই মোট সাবনেট সংখ্যা।",
            version = 1
        ),
        FormulaEntity(
            id = "f_sub_03",
            topic = NetTopic.SUBNETTING.key,
            titleBn = "ব্লক সাইজ বা ম্যাজিক নম্বর (Subnet Block Size)",
            formulaEn = "Block Size = 256 - Interesting Octet of Subnet Mask",
            exampleEn = "Mask 255.255.255.224 (/27) => 256 - 224 = 32 (0, 32, 64, 96...)",
            explanationBn = "যে অকটেটে সাবনেট মাস্ক ২৫৫ বা ০ নয়, সেটিকে ২৫৬ থেকে বিয়োগ করলে প্রতিটি সাবনেটের রেঞ্জের ব্যবধান পাওয়া যায়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_sub_04",
            topic = NetTopic.SUBNETTING.key,
            titleBn = "ওয়াইল্ডকার্ড মাস্ক (Wildcard Mask for ACL & OSPF)",
            formulaEn = "Wildcard Mask = 255.255.255.255 - Subnet Mask",
            exampleEn = "255.255.255.255 - 255.255.255.192 (/26) = 0.0.0.63",
            explanationBn = "OSPF নেটওয়ার্ক স্টেটমেন্ট এবং Cisco ACL-এ কোন বিটগুলো ম্যাচ করবে (0) আর কোনগুলো উপেক্ষা করবে (1) তা বোঝাতে ব্যবহৃত হয়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_cli_01",
            topic = NetTopic.CLI_TOOLS.key,
            titleBn = "ট্রান্সমিশন ডিলে (Transmission Delay)",
            formulaEn = "T_trans = L / R   (L in bits, R in bps)",
            exampleEn = "1500 Bytes on 10 Mbps => (1500*8) / 10^7 = 1.2 ms",
            explanationBn = "একটি সম্পূর্ণ প্যাকেটের সব বিট লিংকে পুশ করতে রাউটার বা নিকের যে সময় লাগে; প্যাকেট সাইজকে বিটে নিতে ৮ দিয়ে গুণ করতে হয়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_cli_02",
            topic = NetTopic.CLI_TOOLS.key,
            titleBn = "প্রোপাগেশন ডিলে (Propagation Delay)",
            formulaEn = "T_prop = d / s   (d = distance in meters, s = speed m/s)",
            exampleEn = "d = 200 km, s = 2x10^8 m/s => 200,000 / 2x10^8 = 1 ms",
            explanationBn = "একটি সিগন্যাল মাধ্যমের মধ্য দিয়ে এক প্রান্ত থেকে অন্য প্রান্তে পৌঁছাতে যে সময় নেয়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_cli_03",
            topic = NetTopic.CLI_TOOLS.key,
            titleBn = "মোট এন্ড-টু-এন্ড নোডাল ডিলে (Total Nodal Delay)",
            formulaEn = "d_nodal = d_proc + d_queue + d_trans + d_prop",
            exampleEn = "Processing + Queuing + Transmission + Propagation",
            explanationBn = "একটি প্যাকেট এক হপ অতিক্রম করতে মোট ৪ ধরনের দেরির সম্মুখীন হয়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_cli_04",
            topic = NetTopic.CLI_TOOLS.key,
            titleBn = "ব্যান্ডউইথ-ডিলে প্রোডাক্ট (Bandwidth-Delay Product)",
            formulaEn = "BDP = Bandwidth (bps) * RTT (seconds)",
            exampleEn = "100 Mbps * 20 ms = 2,000,000 bits = 250 KB",
            explanationBn = "নেটওয়ার্ক পাইপে একসাথে আন-অ্যাকনলেজড অবস্থায় সর্বোচ্চ কত বিট থাকতে পারে এবং আদর্শ TCP উইন্ডো সাইজ নির্দেশ করে।",
            version = 1
        ),
        FormulaEntity(
            id = "f_tcp_01",
            topic = NetTopic.TCP_IP.key,
            titleBn = "শ্যানন ক্যাপাসিটি সূত্র (Shannon Channel Capacity)",
            formulaEn = "C = B * log2(1 + SNR)   (SNR in linear ratio, not dB)",
            exampleEn = "SNR_dB = 10*log10(SNR) | 30 dB => SNR = 1000",
            explanationBn = "নয়েজযুক্ত চ্যানেলে তাত্ত্বিক সর্বোচ্চ কত bps গতিতে এরর-ফ্রি ডেটা পাঠানো যাবে তা নির্ণয় করে।",
            version = 1
        ),
        FormulaEntity(
            id = "f_tcp_02",
            topic = NetTopic.TCP_IP.key,
            titleBn = "নাইকুইস্ট বিট রেট (Nyquist Noiseless Bit Rate)",
            formulaEn = "C = 2 * B * log2(L)   (B = Bandwidth Hz, L = Signal Levels)",
            exampleEn = "B = 3000 Hz, L = 8 => 2 * 3000 * 3 = 18,000 bps",
            explanationBn = "নয়েজমুক্ত চ্যানেলে সিগন্যাল লেভেল (L) বাড়িয়ে সর্বোচ্চ কত বিট রেট পাওয়া যাবে তা হিসাব করে।",
            version = 1
        ),
        FormulaEntity(
            id = "f_rt_01",
            topic = NetTopic.ROUTING.key,
            titleBn = "OSPF লিংক কস্ট সূত্র (OSPF Metric Cost)",
            formulaEn = "Cost = Reference Bandwidth / Interface Bandwidth",
            exampleEn = "Default Ref = 100 Mbps | FastEth(100M) = 1 | Eth(10M) = 10",
            explanationBn = "কম Cost-যুক্ত পথটিই OSPF সেরা পথ হিসেবে রাউটিং টেবিলে যুক্ত করে।",
            version = 1
        ),
        FormulaEntity(
            id = "f_rt_02",
            topic = NetTopic.ROUTING.key,
            titleBn = "প্রধান রাউটিং Administrative Distance তালিকা",
            formulaEn = "Connected:0 | Static:1 | eBGP:20 | EIGRP:90 | OSPF:110 | RIP:120 | iBGP:200",
            exampleEn = "Lower AD wins when two protocols learn the same prefix",
            explanationBn = "একই গন্তব্যের পথ একাধিক রাউটিং প্রোটোকল থেকে শিখলে রাউটার সবচেয়ে কম AD মানের উৎসকে বিশ্বাস করে।",
            version = 1
        ),
        FormulaEntity(
            id = "f_cli_05",
            topic = NetTopic.CLI_TOOLS.key,
            titleBn = "অত্যাবশ্যক Cisco ও Linux ট্রাবলশুটিং CLI কমান্ড",
            formulaEn = "ping | traceroute / tracert | nslookup / dig | arp -a | ss -tulnp | show ip route",
            exampleEn = "tcpdump -i eth0 port 443 | show running-config | show vlan brief",
            explanationBn = "ভাইভা এবং প্র্যাকটিক্যাল ল্যাব টেস্টে নেটওয়ার্ক সংযোগ, পোর্ট ও রাউটিং যাচাইয়ের জন্য সবচেয়ে ব্যবহৃত কমান্ড।",
            version = 1
        )
    )
}
