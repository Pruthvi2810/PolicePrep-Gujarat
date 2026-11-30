package com.example.data

import com.example.model.CommunityMessage
import com.example.model.CommunityRoom
import com.example.model.ExamQuestion
import com.example.model.ExamTestBundle
import com.example.model.ExamTestRecord
import com.example.model.ForumThread
import com.example.model.LeaderboardEntry
import com.example.model.PhysicalStandardRule
import com.example.model.RecruitmentNotice
import com.example.model.SubscriptionPlan
import com.example.model.SyllabusTopicItem

object SeedCatalog {

    val gujaratDistricts = listOf(
        "Ahmedabad", "Amreli", "Anand", "Aravalli", "Banaskantha", "Bharuch",
        "Bhavnagar", "Botad", "Chhota Udaipur", "Dahod", "Dang", "Devbhoomi Dwarka",
        "Gandhinagar", "Gir Somnath", "Jamnagar", "Junagadh", "Kheda", "Kutch",
        "Mahisagar", "Mehsana", "Morbi", "Narmada", "Navsari", "Panchmahal",
        "Patan", "Porbandar", "Rajkot", "Sabarkantha", "Surat", "Surendranagar",
        "Tapi", "Vadodara", "Valsad"
    )

    val applyJobOptions = listOf("LRD", "PSI", "BOTH")
    val reservationCategories = listOf("GENERAL", "EWS", "OBC", "SC", "ST", "EX_ARMY")
    val genderOptions = listOf("Male", "Female", "Other")

    fun categoryLabel(code: String): String = when (code.uppercase()) {
        "EX_ARMY" -> "EX ARMY"
        "Unspecified" -> "Not specified"
        else -> code.uppercase()
    }

    val communityRooms = listOf(
        CommunityRoom("general", "General Discussion", "સામાન્ય ચર્ચા", "Study tips, schedules & motivation"),
        CommunityRoom("gujarat_police", "Gujarat Police Recruitment", "ગુજરાત પોલીસ ભરતી", "Official rule discussions & exam updates"),
        CommunityRoom("psi_prep", "PSI Preparation", "PSI તૈયારી", "Paper 1 & 2 strategy, IPC/BNS & Constitution"),
        CommunityRoom("constable_prep", "LRD / Constable", "LRD / કોન્સ્ટેબલ", "MCQ practice & cut-off analysis"),
        CommunityRoom("maths_reasoning", "Maths & Reasoning", "ગણિત અને તાર્કિક", "Step-by-step shortcuts and puzzles"),
        CommunityRoom("gujarati_grammar", "Gujarati Grammar", "ગુજરાતી વ્યાકરણ", "Chhand, Alankar, Sandhi & Samas"),
        CommunityRoom("current_affairs", "Current Affairs", "વર્તમાન પ્રવાહો", "Gujarat & National daily updates"),
        CommunityRoom("physical_prep", "Physical Preparation", "શારીરિક કસોટી", "5000m / 1600m running stamina & ground tips")
    )

    val sampleCommunityMessages = listOf(
        CommunityMessage(
            id = "sample_1",
            roomId = "general",
            authorId = "sample_u1",
            authorUsername = "aarav_gandhinagar",
            text = "Completed the 20-question Mega Demo Test today! Focus on Constitution Articles 14-32 for easy marks."
        ),
        CommunityMessage(
            id = "sample_2",
            roomId = "general",
            authorId = "sample_u2",
            authorUsername = "priya_surat",
            text = "Morning 5000m timing dropped to 21m 40s. Consistency on pace really helps!"
        ),
        CommunityMessage(
            id = "sample_3",
            roomId = "psi_prep",
            authorId = "sample_u3",
            authorUsername = "kiran_rajkot",
            text = "For PSI Paper 1, revise BNS & BNSS basics alongside Indian Polity."
        )
    )

    val forumSubjects = listOf(
        "Indian Constitution",
        "Law & Policing",
        "Gujarat GK & History",
        "Maths & Reasoning",
        "Gujarati Grammar",
        "Physical Prep",
        "General"
    )

    val sampleForumThreads = listOf(
        ForumThread(
            id = "sample_thread_1",
            authorId = "sample_u1",
            authorUsername = "aarav_gandhinagar",
            threadType = "study_tip",
            examType = "PSI",
            subject = "Indian Constitution",
            title = "Quick trick to remember Writs under Article 32 & 226",
            body = "Use the mnemonic H-M-P-C-Q: Habeas Corpus (produce body), Mandamus (we command), Prohibition (forbid lower court), Certiorari (quash/transfer), Quo-Warranto (by what authority). Revise once before sleeping!",
            replyCount = 2L
        ),
        ForumThread(
            id = "sample_thread_2",
            authorId = "sample_u2",
            authorUsername = "priya_surat",
            threadType = "question",
            examType = "LRD",
            subject = "Physical Prep",
            title = "How to improve 5000m running pace in the final 2 weeks?",
            body = "Currently clocking 23m 45s on ground track. Should I focus on 800m interval sprints twice a week or steady 5km tempo runs to reach under 22 minutes?",
            replyCount = 1L
        ),
        ForumThread(
            id = "sample_thread_3",
            authorId = "sample_u3",
            authorUsername = "kiran_rajkot",
            threadType = "study_tip",
            examType = "PSI",
            subject = "Law & Policing",
            title = "BNS vs IPC mapping checklist for Paper 1",
            body = "Make a 2-column notebook mapping core offences (Murder 302->103, Theft 378->303, Robbery 392->309) and solve 25 PYQ questions right after each chapter.",
            replyCount = 0L
        )
    )

    val sampleLeaderboardEntries = listOf(
        LeaderboardEntry(
            id = "sample_lb_1",
            userId = "sample_u1",
            username = "aarav_gandhinagar",
            district = "Gandhinagar",
            examType = "PSI",
            testId = "demo_psi_01",
            testTitle = "Gujarat Police Mega Demo (20 Qs)",
            score = 18.75,
            accuracyPercent = 95.0,
            timeConsumedSec = 680L
        ),
        LeaderboardEntry(
            id = "sample_lb_1b",
            userId = "sample_u1",
            username = "aarav_gandhinagar",
            district = "Gandhinagar",
            examType = "PSI",
            testId = "psi_const_01",
            testTitle = "Indian Constitution & Polity Mock",
            score = 19.0,
            accuracyPercent = 96.0,
            timeConsumedSec = 710L
        ),
        LeaderboardEntry(
            id = "sample_lb_1c",
            userId = "sample_u1",
            username = "aarav_gandhinagar",
            district = "Gandhinagar",
            examType = "PSI",
            testId = "psi_law_01",
            testTitle = "BNS & Policing Practice Set",
            score = 17.75,
            accuracyPercent = 91.0,
            timeConsumedSec = 790L
        ),
        LeaderboardEntry(
            id = "sample_lb_2",
            userId = "sample_u2",
            username = "priya_surat",
            district = "Surat",
            examType = "PSI",
            testId = "demo_psi_01",
            testTitle = "Gujarat Police Mega Demo (20 Qs)",
            score = 17.5,
            accuracyPercent = 90.0,
            timeConsumedSec = 745L
        ),
        LeaderboardEntry(
            id = "sample_lb_2b",
            userId = "sample_u2",
            username = "priya_surat",
            district = "Surat",
            examType = "PSI",
            testId = "psi_const_01",
            testTitle = "Indian Constitution & Polity Mock",
            score = 18.0,
            accuracyPercent = 92.0,
            timeConsumedSec = 760L
        ),
        LeaderboardEntry(
            id = "sample_lb_2c",
            userId = "sample_u2",
            username = "priya_surat",
            district = "Surat",
            examType = "LRD",
            testId = "lrd_gk_01",
            testTitle = "Gujarat GK & History Drill",
            score = 16.5,
            accuracyPercent = 87.0,
            timeConsumedSec = 820L
        ),
        LeaderboardEntry(
            id = "sample_lb_3",
            userId = "sample_u3",
            username = "raj_vadodara",
            district = "Vadodara",
            examType = "LRD",
            testId = "demo_psi_01",
            testTitle = "Gujarat Police Mega Demo (20 Qs)",
            score = 16.25,
            accuracyPercent = 85.0,
            timeConsumedSec = 810L
        ),
        LeaderboardEntry(
            id = "sample_lb_3b",
            userId = "sample_u3",
            username = "raj_vadodara",
            district = "Vadodara",
            examType = "LRD",
            testId = "lrd_gk_01",
            testTitle = "Gujarat GK & History Drill",
            score = 17.0,
            accuracyPercent = 88.0,
            timeConsumedSec = 795L
        ),
        LeaderboardEntry(
            id = "sample_lb_3c",
            userId = "sample_u3",
            username = "raj_vadodara",
            district = "Vadodara",
            examType = "LRD",
            testId = "lrd_math_01",
            testTitle = "Maths & Reasoning Speed Test",
            score = 15.5,
            accuracyPercent = 84.0,
            timeConsumedSec = 840L
        ),
        LeaderboardEntry(
            id = "sample_lb_4",
            userId = "sample_u4",
            username = "neha_rajkot",
            district = "Rajkot",
            examType = "JAIL_SEPOY",
            testId = "demo_psi_01",
            testTitle = "Gujarat Police Mega Demo (20 Qs)",
            score = 18.25,
            accuracyPercent = 92.0,
            timeConsumedSec = 705L
        ),
        LeaderboardEntry(
            id = "sample_lb_4b",
            userId = "sample_u4",
            username = "neha_rajkot",
            district = "Rajkot",
            examType = "JAIL_SEPOY",
            testId = "sepoy_guj_01",
            testTitle = "Gujarati Grammar Full Drill",
            score = 17.25,
            accuracyPercent = 89.0,
            timeConsumedSec = 730L
        ),
        LeaderboardEntry(
            id = "sample_lb_5",
            userId = "sample_u5",
            username = "kiran_ahmedabad",
            district = "Ahmedabad",
            examType = "GPSC",
            testId = "gpsc_gs_01",
            testTitle = "GPSC Class 1-2 Polity Sprint",
            score = 16.75,
            accuracyPercent = 86.0,
            timeConsumedSec = 780L
        ),
        LeaderboardEntry(
            id = "sample_lb_5b",
            userId = "sample_u5",
            username = "kiran_ahmedabad",
            district = "Ahmedabad",
            examType = "PSI",
            testId = "demo_psi_01",
            testTitle = "Gujarat Police Mega Demo (20 Qs)",
            score = 15.5,
            accuracyPercent = 82.0,
            timeConsumedSec = 850L
        ),
        LeaderboardEntry(
            id = "sample_lb_6",
            userId = "sample_u6",
            username = "mitesh_bhavnagar",
            district = "Bhavnagar",
            examType = "GSSSB",
            testId = "gsssb_01",
            testTitle = "GSSSB Reasoning & Current Affairs",
            score = 15.0,
            accuracyPercent = 80.0,
            timeConsumedSec = 860L
        ),
        LeaderboardEntry(
            id = "sample_lb_6b",
            userId = "sample_u6",
            username = "mitesh_bhavnagar",
            district = "Bhavnagar",
            examType = "GSSSB",
            testId = "demo_psi_01",
            testTitle = "Gujarat Police Mega Demo (20 Qs)",
            score = 14.5,
            accuracyPercent = 78.0,
            timeConsumedSec = 890L
        )
    )

    val demoTests: List<ExamTestBundle> = listOf(
        ExamTestBundle(
            meta = ExamTestRecord(
                id = "demo_psi_01",
                title = "Gujarat Police Mega Demo Test (20 Questions)",
                titleGu = "ગુજરાત પોલીસ મેગા ડેમો ટેસ્ટ (૨૦ પ્રશ્નો)",
                category = "DEMO",
                examType = "PSI",
                subject = "All Core Subjects",
                difficulty = "Medium",
                durationMinutes = 20L,
                totalMarks = 20.0,
                negativeMarking = 0.25,
                premium = false,
                published = true,
                questionCount = 20L
            ),
            questions = listOf(
                ExamQuestion(
                    id = "q_demo_1",
                    subject = "Indian Constitution",
                    topic = "Fundamental Rights",
                    questionEn = "Which Article of the Indian Constitution guarantees Protection of Life and Personal Liberty?",
                    questionGu = "ભારતીય બંધારણનો કયો અનુચ્છેદ જીવન અને વ્યક્તિગત સ્વતંત્રતાના રક્ષણની ખાતરી આપે છે?",
                    optionsEn = listOf("Article 19", "Article 21", "Article 25", "Article 32"),
                    optionsGu = listOf("અનુચ્છેદ ૧૯", "અનુચ્છેદ ૨૧", "અનુચ્છેદ ૨૫", "અનુચ્છેદ ૩૨"),
                    correctIndices = listOf(1),
                    explanationEn = "Article 21 states that no person shall be deprived of his life or personal liberty except according to procedure established by law.",
                    explanationGu = "અનુચ્છેદ ૨૧ મુજબ કાયદા દ્વારા સ્થાપિત પ્રક્રિયા સિવાય કોઈપણ વ્યક્તિને તેના જીવન કે વ્યક્તિગત સ્વતંત્રતાથી વંચિત રાખી શકાય નહીં."
                ),
                ExamQuestion(
                    id = "q_demo_2",
                    subject = "Indian Constitution",
                    topic = "Constitutional Remedies",
                    questionEn = "Dr. B.R. Ambedkar called which Article the 'Heart and Soul' of the Indian Constitution?",
                    questionGu = "ડો. બી.આર. આંબેડકરે ભારતીય બંધારણના કયા અનુચ્છેદને 'બંધારણનો આત્મા' કહ્યો છે?",
                    optionsEn = listOf("Article 14", "Article 19", "Article 32", "Article 44"),
                    optionsGu = listOf("અનુચ્છેદ ૧૪", "અનુચ્છેદ ૧૯", "અનુચ્છેદ ૩૨", "અનુચ્છેદ ૪૪"),
                    correctIndices = listOf(2),
                    explanationEn = "Article 32 grants the right to move the Supreme Court for enforcement of Fundamental Rights via writs.",
                    explanationGu = "અનુચ્છેદ ૩૨ મૂળભૂત અધિકારોના રક્ષણ માટે સુપ્રીમ કોર્ટમાં જવાની બંધારણીય ઉપચારનો અધિકાર આપે છે."
                ),
                ExamQuestion(
                    id = "q_demo_3",
                    subject = "Indian Constitution",
                    topic = "Panchayati Raj",
                    questionEn = "Which Constitutional Amendment gave constitutional status to Panchayati Raj Institutions?",
                    questionGu = "કયા બંધારણીય સુધારા દ્વારા પંચાયતી રાજ સંસ્થાઓને બંધારણીય દરજ્જો મળ્યો?",
                    optionsEn = listOf("42nd Amendment", "44th Amendment", "73rd Amendment", "86th Amendment"),
                    optionsGu = listOf("૪૨મો સુધારો", "૪૪મો સુધારો", "૭૩મો સુધારો", "૮૬મો સુધારો"),
                    correctIndices = listOf(2),
                    explanationEn = "The 73rd Constitutional Amendment Act, 1992 added Part IX and the 11th Schedule.",
                    explanationGu = "૭૩મા બંધારણીય સુધારા અધિનિયમ, ૧૯૯૨ દ્વારા ભાગ-૯ અને ૧૧મી અનુસૂચિ ઉમેરવામાં આવી."
                ),
                ExamQuestion(
                    id = "q_demo_4",
                    subject = "Indian Constitution",
                    topic = "DPSP",
                    questionEn = "Uniform Civil Code (UCC) is mentioned under which Article?",
                    questionGu = "સમાન નાગરિક સંહિતા (UCC) નો ઉલ્લેખ કયા અનુચ્છેદમાં છે?",
                    optionsEn = listOf("Article 40", "Article 44", "Article 48", "Article 51"),
                    optionsGu = listOf("અનુચ્છેદ ૪૦", "અનુચ્છેદ ૪૪", "અનુચ્છેદ ૪૮", "અનુચ્છેદ ૫૧"),
                    correctIndices = listOf(1),
                    explanationEn = "Article 44 under Directive Principles of State Policy covers Uniform Civil Code.",
                    explanationGu = "રાજ્યનીતિના માર્ગદર્શક સિદ્ધાંતોમાં અનુચ્છેદ ૪૪ હેઠળ સમાન નાગરિક ધારાનો ઉલ્લેખ છે."
                ),
                ExamQuestion(
                    id = "q_demo_5",
                    subject = "Gujarat History & Culture",
                    topic = "Heritage Sites",
                    questionEn = "Rani ki Vav (Queen's Stepwell), a UNESCO World Heritage Site, is located in which district of Gujarat?",
                    questionGu = "યુનેસ્કો વર્લ્ડ હેરિટેજ સાઇટ રાણીની વાવ ગુજરાતના કયા જિલ્લામાં આવેલી છે?",
                    optionsEn = listOf("Mehsana", "Patan", "Vadodara", "Junagadh"),
                    optionsGu = listOf("મહેસાણા", "પાટણ", "વડોદરા", "જૂનાગઢ"),
                    correctIndices = listOf(1),
                    explanationEn = "Rani ki Vav was built in the 11th century by Queen Udayamati in Patan.",
                    explanationGu = "રાણીની વાવનું નિર્માણ ૧૧મી સદીમાં રાણી ઉદયમતી દ્વારા પાટણમાં કરાવવામાં આવ્યું હતું."
                ),
                ExamQuestion(
                    id = "q_demo_6",
                    subject = "Gujarat History & Culture",
                    topic = "Freedom Struggle",
                    questionEn = "In which year did Mahatma Gandhi lead the historic Dandi Salt March?",
                    questionGu = "મહાત્મા ગાંધીએ ઐતિહાસિક દાંડી કૂચ કયા વર્ષમાં કરી હતી?",
                    optionsEn = listOf("1920", "1928", "1930", "1942"),
                    optionsGu = listOf("૧૯૨૦", "૧૯૨૮", "૧૯૩૦", "૧૯૪૨"),
                    correctIndices = listOf(2),
                    explanationEn = "The Dandi Salt March started on 12 March 1930 from Sabarmati Ashram, Ahmedabad.",
                    explanationGu = "દાંડી કૂચ ૧૨ માર્ચ ૧૯૩૦ ના રોજ સાબરમતી આશ્રમથી શરૂ થઈ હતી."
                ),
                ExamQuestion(
                    id = "q_demo_7",
                    subject = "Gujarat History & Culture",
                    topic = "Satyagraha",
                    questionEn = "Who earned the title 'Sardar' during the Bardoli Satyagraha of 1928?",
                    questionGu = "૧૯૨૮ ના બારડોલી સત્યાગ્રહ દરમિયાન કોને 'સરદાર' નું બિરુદ મળ્યું હતું?",
                    optionsEn = listOf("Morarji Desai", "Vallabhbhai Patel", "Indulal Yagnik", "Ravishankar Maharaj"),
                    optionsGu = listOf("મોરારજી દેસાઈ", "વલ્લભભાઈ પટેલ", "ઇન્દુલાલ યાજ્ઞિક", "રવિશંકર મહારાજ"),
                    correctIndices = listOf(1),
                    explanationEn = "The women of Bardoli conferred the title 'Sardar' upon Vallabhbhai Patel in 1928.",
                    explanationGu = "૧૯૨૮ ના બારડોલી સત્યાગ્રહની સફળતા બાદ બારડોલીની બહેનોએ વલ્લભભાઈ પટેલને 'સરદાર' કહ્યા."
                ),
                ExamQuestion(
                    id = "q_demo_8",
                    subject = "Gujarat Geography",
                    topic = "Coastline",
                    questionEn = "Which Indian state has the longest coastline?",
                    questionGu = "ભારતમાં સૌથી લાંબો દરિયાકિનારો કયા રાજ્ય પાસે છે?",
                    optionsEn = listOf("Maharashtra", "Tamil Nadu", "Gujarat", "Andhra Pradesh"),
                    optionsGu = listOf("મહારાષ્ટ્ર", "તમિલનાડુ", "ગુજરાત", "આંધ્ર પ્રદેશ"),
                    correctIndices = listOf(2),
                    explanationEn = "Gujarat has the longest coastline in India (approx. 1,600 km).",
                    explanationGu = "ગુજરાત ભારતનો સૌથી લાંબો (આશરે ૧,૬૦૦ કિમી) દરિયાકિનારો ધરાવે છે."
                ),
                ExamQuestion(
                    id = "q_demo_9",
                    subject = "Gujarat Geography",
                    topic = "Rivers",
                    questionEn = "Which river is known as the 'Lifeline of Gujarat'?",
                    questionGu = "'ગુજરાતની જીવાદોરી' તરીકે કઈ નદી ઓળખાય છે?",
                    optionsEn = listOf("Sabarmati", "Narmada", "Tapi", "Mahi"),
                    optionsGu = listOf("સાબરમતી", "નર્મદા", "તાપી", "મહી"),
                    correctIndices = listOf(1),
                    explanationEn = "The Narmada River is called the Lifeline of Gujarat due to the Sardar Sarovar Project.",
                    explanationGu = "સરદાર સરોવર યોજનાને કારણે નર્મદા નદીને ગુજરાતની જીવાદોરી કહેવામાં આવે છે."
                ),
                ExamQuestion(
                    id = "q_demo_10",
                    subject = "Gujarat Geography",
                    topic = "Wildlife",
                    questionEn = "Gir National Park, the only natural habitat of the Asiatic Lion, is primarily in which district?",
                    questionGu = "એશિયાઈ સિંહનું એકમાત્ર કુદરતી નિવાસસ્થાન ગીર રાષ્ટ્રીય ઉદ્યાન મુખ્યત્વે કયા જિલ્લામાં છે?",
                    optionsEn = listOf("Junagadh / Gir Somnath", "Bhavnagar", "Kutch", "Jamnagar"),
                    optionsGu = listOf("જૂનાગઢ / ગીર સોમનાથ", "ભાવનગર", "કચ્છ", "જામનગર"),
                    correctIndices = listOf(0),
                    explanationEn = "Gir National Park & Sanctuary spans Junagadh, Gir Somnath, and Amreli districts.",
                    explanationGu = "ગીર રાષ્ટ્રીય ઉદ્યાન મુખ્યત્વે જૂનાગઢ અને ગીર સોમનાથ જિલ્લામાં ફેલાયેલું છે."
                ),
                ExamQuestion(
                    id = "q_demo_11",
                    subject = "Mathematics",
                    topic = "Speed & Distance",
                    questionEn = "A candidate runs 5000 meters in 20 minutes during police ground practice. What is the average speed in km/h?",
                    questionGu = "એક ઉમેદવાર પોલીસ ગ્રાઉન્ડ પ્રેક્ટિસમાં ૨૦ મિનિટમાં ૫૦૦૦ મીટર દોડે છે. તેની સરેરાશ ઝડપ કિમી/કલાકમાં કેટલી?",
                    optionsEn = listOf("12 km/h", "15 km/h", "18 km/h", "20 km/h"),
                    optionsGu = listOf("૧૨ કિમી/કલાક", "૧૫ કિમી/કલાક", "૧૮ કિમી/કલાક", "૨૦ કિમી/કલાક"),
                    correctIndices = listOf(1),
                    explanationEn = "Distance = 5 km. Time = 20/60 = 1/3 hour. Speed = 5 / (1/3) = 15 km/h.",
                    explanationGu = "અંતર = ૫ કિમી. સમય = ૨૦/૬૦ = ૧/૩ કલાક. ઝડપ = ૫ / (૧/૩) = ૧૫ કિમી/કલાક."
                ),
                ExamQuestion(
                    id = "q_demo_12",
                    subject = "Mathematics",
                    topic = "Percentage",
                    questionEn = "If 25% of a number is 75, what is 40% of that number?",
                    questionGu = "જો કોઈ સંખ્યાના ૨૫% બરાબર ૭૫ થાય, તો તે સંખ્યાના ૪૦% કેટલા થાય?",
                    optionsEn = listOf("100", "120", "140", "150"),
                    optionsGu = listOf("૧૦૦", "૧૨૦", "૧૪૦", "૧૫૦"),
                    correctIndices = listOf(1),
                    explanationEn = "Number = 75 × 4 = 300. 40% of 300 = (40/100) × 300 = 120.",
                    explanationGu = "સંખ્યા = 75 × 4 = 300. 300 ના 40% = 120."
                ),
                ExamQuestion(
                    id = "q_demo_13",
                    subject = "Mathematics",
                    topic = "Average",
                    questionEn = "What is the average of the first five prime numbers?",
                    questionGu = "પ્રથમ પાંચ અવિભાજ્ય (Prime) સંખ્યાઓની સરાસરી કેટલી થાય?",
                    optionsEn = listOf("5.0", "5.6", "6.2", "5.4"),
                    optionsGu = listOf("૫.૦", "૫.૬", "૬.૨", "૫.૪"),
                    correctIndices = listOf(1),
                    explanationEn = "First five primes: 2, 3, 5, 7, 11. Sum = 28. Average = 28 / 5 = 5.6.",
                    explanationGu = "પ્રથમ પાંચ અવિભાજ્ય સંખ્યાઓ: 2, 3, 5, 7, 11. સરવાળો = 28. સરાસરી = 28 / 5 = 5.6."
                ),
                ExamQuestion(
                    id = "q_demo_14",
                    subject = "Reasoning",
                    topic = "Number Series",
                    questionEn = "Find the next number in the series: 3, 9, 27, 81, ?",
                    questionGu = "શ્રેણીમાં આગળની સંખ્યા શોધો: 3, 9, 27, 81, ?",
                    optionsEn = listOf("162", "216", "243", "324"),
                    optionsGu = listOf("૧૬૨", "૨૧૬", "૨૪૩", "૩૨૪"),
                    correctIndices = listOf(2),
                    explanationEn = "Each term is multiplied by 3: 81 × 3 = 243.",
                    explanationGu = "દરેક પદને ૩ વડે ગુણવામાં આવે છે: 81 × 3 = 243."
                ),
                ExamQuestion(
                    id = "q_demo_15",
                    subject = "Reasoning",
                    topic = "Direction Sense",
                    questionEn = "A cadet walks 3 km North, then turns right and walks 4 km East. How far is the cadet from the starting point?",
                    questionGu = "એક કેડેટ ૩ કિમી ઉત્તર તરફ ચાલે છે, પછી જમણે વળી ૪ કિમી પૂર્વ તરફ ચાલે છે. તે શરૂઆતના બિંદુથી કેટલા કિમી દૂર હશે?",
                    optionsEn = listOf("5 km", "6 km", "7 km", "1 km"),
                    optionsGu = listOf("૫ કિમી", "૬ કિમી", "૭ કિમી", "૧ કિમી"),
                    correctIndices = listOf(0),
                    explanationEn = "By Pythagoras theorem: sqrt(3² + 4²) = sqrt(9 + 16) = 5 km.",
                    explanationGu = "પાયથાગોરસના પ્રમેય મુજબ: √(3² + 4²) = √25 = 5 કિમી."
                ),
                ExamQuestion(
                    id = "q_demo_16",
                    subject = "Gujarati Grammar",
                    topic = "Samas",
                    questionEn = "'દશાનન' કયો સમાસ છે?",
                    questionGu = "'દશાનન' શબ્દ કયા સમાસનું ઉદાહરણ છે?",
                    optionsEn = listOf("દ્વંદ્વ સમાસ", "બહુવ્રીહિ સમાસ", "કર્મધારય સમાસ", "તત્પુરુષ સમાસ"),
                    optionsGu = listOf("દ્વંદ્વ સમાસ", "બહુવ્રીહિ સમાસ", "કર્મધારય સમાસ", "તત્પુરુષ સમાસ"),
                    correctIndices = listOf(1),
                    explanationEn = "દશ છે આનન (મુખ) જેના તે (રાવણ) — અન્ય પદ પ્રધાન હોવાથી બહુવ્રીહિ સમાસ છે.",
                    explanationGu = "દશ છે આનન (મુખ) જેના તે (રાવણ) — અન્ય પદ પ્રધાન હોવાથી બહુવ્રીહિ સમાસ છે."
                ),
                ExamQuestion(
                    id = "q_demo_17",
                    subject = "Gujarati Grammar",
                    topic = "Alankar",
                    questionEn = "'દમયંતીનું મુખ જાણે પૂનમનો ચંદ્ર' — અલંકાર ઓળખાવો.",
                    questionGu = "'દમયંતીનું મુખ જાણે પૂનમનો ચંદ્ર' — કયો અલંકાર છે?",
                    optionsEn = listOf("ઉપમા", "ઉત્પ્રેક્ષા", "રૂપક", "વ્યતિરેક"),
                    optionsGu = listOf("ઉપમા", "ઉત્પ્રેક્ષા", "રૂપક", "વ્યતિરેક"),
                    correctIndices = listOf(1),
                    explanationEn = "'જાણે, રખે, શકે' જેવા વાચક શબ્દો આવે ત્યારે ઉત્પ્રેક્ષા અલંકાર બને છે.",
                    explanationGu = "'જાણે, રખે, શકે' જેવા સંભાવનાદર્શક શબ્દો હોવાથી ઉત્પ્રેક્ષા અલંકાર છે."
                ),
                ExamQuestion(
                    id = "q_demo_18",
                    subject = "Science & Computer",
                    topic = "Computer Basics",
                    questionEn = "What does 'CPU' stand for in computer fundamentals?",
                    questionGu = "કમ્પ્યુટરમાં 'CPU' નું પૂરું નામ શું છે?",
                    optionsEn = listOf(
                        "Central Process Unit",
                        "Central Processing Unit",
                        "Computer Personal Unit",
                        "Central Program Unit"
                    ),
                    optionsGu = listOf(
                        "સેન્ટ્રલ પ્રોસેસ યુનિટ",
                        "સેન્ટ્રલ પ્રોસેસિંગ યુનિટ",
                        "કમ્પ્યુટર પર્સનલ યુનિટ",
                        "સેન્ટ્રલ પ્રોગ્રામ યુનિટ"
                    ),
                    correctIndices = listOf(1),
                    explanationEn = "CPU stands for Central Processing Unit — the primary processing unit of a computer.",
                    explanationGu = "CPU એટલે સેન્ટ્રલ પ્રોસેસિંગ યુનિટ."
                ),
                ExamQuestion(
                    id = "q_demo_19",
                    subject = "Science & Computer",
                    topic = "Physics",
                    questionEn = "What is the SI unit of electric current?",
                    questionGu = "વિદ્યુત પ્રવાહનો SI એકમ કયો છે?",
                    optionsEn = listOf("Volt", "Ohm", "Ampere", "Watt"),
                    optionsGu = listOf("વોલ્ટ", "ઓહ્મ", "એમ્પીયર", "વોટ"),
                    correctIndices = listOf(2),
                    explanationEn = "Ampere (A) is the SI unit of electric current.",
                    explanationGu = "વિદ્યુત પ્રવાહનો SI એકમ એમ્પીયર (A) છે."
                ),
                ExamQuestion(
                    id = "q_demo_20",
                    subject = "Policing & Current Affairs",
                    topic = "Emergency Systems",
                    questionEn = "Which helpline number serves as the unified Pan-India emergency response number?",
                    questionGu = "ભારતમાં એકીકૃત ઇમરજન્સી રિસ્પોન્સ હેલ્પલાઇન નંબર કયો છે?",
                    optionsEn = listOf("100 only", "112", "1098", "181"),
                    optionsGu = listOf("ફક્ત ૧૦૦", "૧૧૨", "૧૦૯૮", "૧૮૧"),
                    correctIndices = listOf(1),
                    explanationEn = "112 is India's unified Emergency Response Support System (ERSS) number.",
                    explanationGu = "૧૧૨ એ ભારતનો એકીકૃત ઇમરજન્સી રિસ્પોન્સ સપોર્ટ સિસ્ટમ (ERSS) નંબર છે."
                )
            )
        ),
        ExamTestBundle(
            meta = ExamTestRecord(
                id = "subject_gk_lrd_01",
                title = "LRD Constable: Gujarat GK & Geography",
                titleGu = "LRD કોન્સ્ટેબલ: ગુજરાત સામાન્ય જ્ઞાન અને ભૂગોળ",
                category = "SUBJECT",
                examType = "LRD",
                subject = "Gujarat History & Culture",
                difficulty = "Easy",
                durationMinutes = 12L,
                totalMarks = 10.0,
                negativeMarking = 0.25,
                premium = false,
                published = true,
                questionCount = 4L
            ),
            questions = listOf(
                ExamQuestion(
                    id = "q_lrd_1",
                    subject = "Gujarat Geography",
                    topic = "Coastline",
                    questionEn = "Which Indian state has the longest coastline?",
                    questionGu = "ભારતમાં સૌથી લાંબો દરિયાકિનારો કયા રાજ્ય પાસે છે?",
                    optionsEn = listOf("Maharashtra", "Tamil Nadu", "Gujarat", "Andhra Pradesh"),
                    optionsGu = listOf("મહારાષ્ટ્ર", "તમિલનાડુ", "ગુજરાત", "આંધ્ર પ્રદેશ"),
                    correctIndices = listOf(2),
                    explanationEn = "Gujarat has the longest coastline in India (approx. 1,600 km).",
                    explanationGu = "ગુજરાત ભારતનો સૌથી લાંબો (આશરે ૧,૬૦૦ કિમી) દરિયાકિનારો ધરાવે છે."
                ),
                ExamQuestion(
                    id = "q_lrd_2",
                    subject = "Gujarat Geography",
                    topic = "Rivers",
                    questionEn = "Which river flows into the Gulf of Khambhat and is known as the 'Lifeline of Gujarat'?",
                    questionGu = "ખંભાતના અખાતને મળતી અને 'ગુજરાતની જીવાદોરી' તરીકે ઓળખાતી નદી કઈ છે?",
                    optionsEn = listOf("Sabarmati", "Narmada", "Tapi", "Mahi"),
                    optionsGu = listOf("સાબરમતી", "નર્મદા", "તાપી", "મહી"),
                    correctIndices = listOf(1),
                    explanationEn = "The Narmada River is called the Lifeline of Gujarat due to the Sardar Sarovar Project.",
                    explanationGu = "સરદાર સરોવર યોજનાને કારણે નર્મદા નદીને ગુજરાતની જીવાદોરી કહેવામાં આવે છે."
                ),
                ExamQuestion(
                    id = "q_lrd_3",
                    subject = "Computer Knowledge",
                    topic = "Shortcuts",
                    questionEn = "What does 'CPU' stand for in computer fundamentals?",
                    questionGu = "કમ્પ્યુટરમાં 'CPU' નું પૂરું નામ શું છે?",
                    optionsEn = listOf(
                        "Central Process Unit",
                        "Central Processing Unit",
                        "Computer Personal Unit",
                        "Central Program Unit"
                    ),
                    optionsGu = listOf(
                        "સેન્ટ્રલ પ્રોસેસ યુનિટ",
                        "સેન્ટ્રલ પ્રોસેસિંગ યુનિટ",
                        "કમ્પ્યુટર પર્સનલ યુનિટ",
                        "સેન્ટ્રલ પ્રોગ્રામ યુનિટ"
                    ),
                    correctIndices = listOf(1),
                    explanationEn = "CPU stands for Central Processing Unit — the brain of the computer.",
                    explanationGu = "CPU એટલે સેન્ટ્રલ પ્રોસેસિંગ યુનિટ."
                ),
                ExamQuestion(
                    id = "q_lrd_4",
                    subject = "Indian Constitution",
                    topic = "Panchayati Raj",
                    questionEn = "Which Constitutional Amendment gave constitutional status to Panchayati Raj Institutions?",
                    questionGu = "કયા બંધારણીય સુધારા દ્વારા પંચાયતી રાજ સંસ્થાઓને બંધારણીય દરજ્જો મળ્યો?",
                    optionsEn = listOf("42nd Amendment", "44th Amendment", "73rd Amendment", "86th Amendment"),
                    optionsGu = listOf("૪૨મો સુધારો", "૪૪મો સુધારો", "૭૩મો સુધારો", "૮૬મો સુધારો"),
                    correctIndices = listOf(2),
                    explanationEn = "The 73rd Constitutional Amendment Act, 1992 added Part IX and the 11th Schedule.",
                    explanationGu = "૭૩મા બંધારણીય સુધારા અધિનિયમ, ૧૯૯૨ દ્વારા ભાગ-૯ અને ૧૧મી અનુસૂચિ ઉમેરવામાં આવી."
                )
            )
        ),
        ExamTestBundle(
            meta = ExamTestRecord(
                id = "full_mock_psi_01",
                title = "PSI Full Mock Paper (200 Marks Simulation)",
                titleGu = "PSI ફુલ મોક પેપર (૨૦૦ ગુણ સિમ્યુલેશન)",
                category = "FULL_MOCK",
                examType = "PSI",
                subject = "All Subjects",
                difficulty = "Hard",
                durationMinutes = 120L,
                totalMarks = 200.0,
                negativeMarking = 0.25,
                premium = true,
                published = true,
                questionCount = 100L
            ),
            questions = listOf(
                ExamQuestion(
                    id = "q_mock_1",
                    subject = "Indian Constitution",
                    topic = "Directive Principles",
                    questionEn = "Uniform Civil Code is mentioned under which Article of the Constitution of India?",
                    questionGu = "ભારતીય બંધારણના કયા અનુચ્છેદમાં સમાન નાગરિક ધારા (UCC) નો ઉલ્લેખ છે?",
                    optionsEn = listOf("Article 40", "Article 44", "Article 48", "Article 50"),
                    optionsGu = listOf("અનુચ્છેદ ૪૦", "અનુચ્છેદ ૪૪", "અનુચ્છેદ ૪૮", "અનુચ્છેદ ૫૦"),
                    correctIndices = listOf(1),
                    explanationEn = "Article 44 (Part IV - DPSP) directs the State to endeavour to secure a Uniform Civil Code.",
                    explanationGu = "અનુચ્છેદ ૪૪ (રાજ્યનીતિના માર્ગદર્શક સિદ્ધાંતો) માં સમાન નાગરિક સંહિતાનો ઉલ્લેખ છે."
                ),
                ExamQuestion(
                    id = "q_mock_2",
                    subject = "Science",
                    topic = "Physics",
                    questionEn = "What is the SI unit of electric current?",
                    questionGu = "વિદ્યુત પ્રવાહનો SI એકમ કયો છે?",
                    optionsEn = listOf("Volt", "Ohm", "Ampere", "Watt"),
                    optionsGu = listOf("વોલ્ટ", "ઓહ્મ", "એમ્પીયર", "વોટ"),
                    correctIndices = listOf(2),
                    explanationEn = "Ampere (A) is the SI unit of electric current.",
                    explanationGu = "વિદ્યુત પ્રવાહનો SI એકમ એમ્પીયર (A) છે."
                ),
                ExamQuestion(
                    id = "q_mock_3",
                    subject = "Indian History",
                    topic = "Freedom Struggle",
                    questionEn = "In which year did Mahatma Gandhi lead the Dandi Salt March?",
                    questionGu = "મહાત્મા ગાંધીએ દાંડી કૂચ કયા વર્ષમાં કરી હતી?",
                    optionsEn = listOf("1920", "1930", "1942", "1947"),
                    optionsGu = listOf("૧૯૨૦", "૧૯૩૦", "૧૯૪૨", "૧૯૪૭"),
                    correctIndices = listOf(1),
                    explanationEn = "The Dandi Salt March began on 12 March 1930 from Sabarmati Ashram.",
                    explanationGu = "દાંડી કૂચ ૧૨ માર્ચ ૧૯૩૦ ના રોજ સાબરમતી આશ્રમથી શરૂ થઈ હતી."
                )
            )
        ),
        ExamTestBundle(
            meta = ExamTestRecord(
                id = "pyq_lrd_2022",
                title = "LRD Constable Previous Year Practice",
                titleGu = "LRD કોન્સ્ટેબલ અગાઉના વર્ષનું પ્રશ્નપત્ર",
                category = "PYQ",
                examType = "LRD",
                subject = "Mixed PYQ",
                difficulty = "Medium",
                durationMinutes = 15L,
                totalMarks = 10.0,
                negativeMarking = 0.25,
                premium = false,
                published = true,
                questionCount = 3L
            ),
            questions = listOf(
                ExamQuestion(
                    id = "q_pyq_1",
                    subject = "Current Affairs & Governance",
                    topic = "Policing",
                    questionEn = "Which helpline number serves as the unified Pan-India emergency response number?",
                    questionGu = "ભારતમાં એકીકૃત ઇમરજન્સી રિસ્પોન્સ હેલ્પલાઇન નંબર કયો છે?",
                    optionsEn = listOf("100 only", "112", "1098", "181"),
                    optionsGu = listOf("ફક્ત ૧૦૦", "૧૧૨", "૧૦૯૮", "૧૮૧"),
                    correctIndices = listOf(1),
                    explanationEn = "112 is India's unified Emergency Response Support System (ERSS) number.",
                    explanationGu = "૧૧૨ એ ભારતનો એકીકૃત ઇમરજન્સી રિસ્પોન્સ સપોર્ટ સિસ્ટમ (ERSS) નંબર છે."
                ),
                ExamQuestion(
                    id = "q_pyq_2",
                    subject = "Reasoning",
                    topic = "Direction Sense",
                    questionEn = "A cadet walks 3 km North, then turns right and walks 4 km East. How far is the cadet from the starting point?",
                    questionGu = "એક કેડેટ ૩ કિમી ઉત્તર તરફ ચાલે છે, પછી જમણે વળી ૪ કિમી પૂર્વ તરફ ચાલે છે. તે શરૂઆતના બિંદુથી કેટલા કિમી દૂર હશે?",
                    optionsEn = listOf("5 km", "6 km", "7 km", "1 km"),
                    optionsGu = listOf("૫ કિમી", "૬ કિમી", "૭ કિમી", "૧ કિમી"),
                    correctIndices = listOf(0),
                    explanationEn = "By Pythagoras theorem: sqrt(3² + 4²) = sqrt(9 + 16) = 5 km.",
                    explanationGu = "પાયથાગોરસના પ્રમેય મુજબ: √(3² + 4²) = √25 = 5 કિમી."
                ),
                ExamQuestion(
                    id = "q_pyq_3",
                    subject = "English Grammar",
                    topic = "Prepositions",
                    questionEn = "Choose the correct preposition: 'The officer is committed ___ public safety.'",
                    questionGu = "યોગ્ય Preposition પસંદ કરો: 'The officer is committed ___ public safety.'",
                    optionsEn = listOf("for", "to", "with", "at"),
                    optionsGu = listOf("for", "to", "with", "at"),
                    correctIndices = listOf(1),
                    explanationEn = "'Committed to' is the standard prepositional collocation.",
                    explanationGu = "'Committed' સાથે હંમેશા 'to' વપરાય છે."
                )
            )
        )
    )

    val syllabusTopics = listOf(
        SyllabusTopicItem("psi_gk_1", "PSI", "Indian Constitution", "Preamble, Fundamental Rights & DPSP", "આમુખ, મૂળભૂત અધિકારો અને માર્ગદર્શક સિદ્ધાંતો", listOf("Articles 12-51A", "Writs under Art. 32", "Important Amendments"), 25, "Focus on Articles 14, 19, 21, 32, and 73rd/74th Amendments."),
        SyllabusTopicItem("psi_law_1", "PSI", "Law & Policing", "Bharatiya Nyaya Sanhita (BNS) & BNSS Overview", "ભારતીય ન્યાય સંહિતા (BNS) અને BNSS પરિચય", listOf("FIR & Investigation", "Arrest & Bail Provisions", "Evidence Principles"), 30, "Compare key IPC sections with updated BNS equivalents."),
        SyllabusTopicItem("psi_guj_1", "PSI", "Gujarati Grammar", "Samas, Alankar, Chhand & Shabd-Samuh", "સમાસ, અલંકાર, છંદ અને શબ્દસમૂહ", listOf("7 Types of Samas", "Arthalankar & Shabdalankar", "Tadbhav / Tatsam"), 20, "Practice 25 MCQs daily from GCERT textbooks."),
        SyllabusTopicItem("lrd_math_1", "LRD", "Mathematics & Reasoning", "Percentage, Ratio, Time-Speed-Distance & Series", "ટકાવારી, ગુણોત્તર, સમય-ઝડપ-અંતર અને શ્રેણી", listOf("Profit & Loss", "Number & Alphabet Series", "Direction & Blood Relations"), 30, "Master mental tables up to 25 and percentage fractions."),
        SyllabusTopicItem("lrd_gj_1", "LRD", "Gujarat History & Culture", "Solanki Era, Freedom Movement & Folk Culture", "સોલંકી યુગ, સ્વાતંત્ર્ય સંગ્રામ અને લોકસંસ્કૃતિ", listOf("Dandi March & Bardoli", "Fairs & Festivals of Gujarat", "Districts & Rivers"), 25, "Use Gujarat district maps while revising rivers and sanctuaries."),
        SyllabusTopicItem("lrd_sci_1", "LRD", "Science & Computer", "Everyday Science, Human Body & Basic IT", "રોજિંદું વિજ્ઞાન, માનવ શરીર અને કમ્પ્યુટર જ્ઞાન", listOf("Vitamins & Diseases", "MS Office & Shortcuts", "Cyber Security Basics"), 15, "Revise Class 6-10 GCERT Science summary tables.")
    )

    val defaultPhysicalStandards = listOf(
        PhysicalStandardRule(
            examType = "PSI",
            gender = "Male",
            runDistanceMeters = 5000,
            maxTimeDisplay = "25 min max (qualifying/merit per latest rules)",
            longJumpTarget = "14 ft / 4.27m (practice target)",
            highJumpTarget = "4 ft / 1.22m (practice target)",
            note = "Configurable academy reference; verify current GPRB gazette.",
            maxRunTimeSeconds = 1500L,
            longJumpTargetMeters = 4.27,
            highJumpTargetMeters = 1.22
        ),
        PhysicalStandardRule(
            examType = "PSI",
            gender = "Female",
            runDistanceMeters = 1600,
            maxTimeDisplay = "9 min 30 sec max (per latest rules)",
            longJumpTarget = "10 ft / 3.05m (practice target)",
            highJumpTarget = "3 ft / 0.91m (practice target)",
            note = "Configurable academy reference; verify current GPRB gazette.",
            maxRunTimeSeconds = 570L,
            longJumpTargetMeters = 3.05,
            highJumpTargetMeters = 0.91
        ),
        PhysicalStandardRule(
            examType = "LRD",
            gender = "Male",
            runDistanceMeters = 5000,
            maxTimeDisplay = "25 min max (qualifying per latest rules)",
            longJumpTarget = "13 ft / 3.96m (practice target)",
            highJumpTarget = "4 ft / 1.22m (practice target)",
            note = "Configurable academy reference; verify current GPRB gazette.",
            maxRunTimeSeconds = 1500L,
            longJumpTargetMeters = 3.96,
            highJumpTargetMeters = 1.22
        ),
        PhysicalStandardRule(
            examType = "LRD",
            gender = "Female",
            runDistanceMeters = 1600,
            maxTimeDisplay = "9 min 30 sec max (per latest rules)",
            longJumpTarget = "9 ft / 2.74m (practice target)",
            highJumpTarget = "3 ft / 0.91m (practice target)",
            note = "Configurable academy reference; verify current GPRB gazette.",
            maxRunTimeSeconds = 570L,
            longJumpTargetMeters = 2.74,
            highJumpTargetMeters = 0.91
        )
    )

    val defaultRecruitments = listOf(
        RecruitmentNotice(
            id = "rec_gprb_psi_2026",
            title = "Gujarat Police Recruitment Board — PSI & Lokrakshak (LRD) Preparation Cycle",
            department = "Gujarat Police Recruitment Board (GPRB) — Academy Summary",
            advtNo = "GPRB/2025-26/01",
            examType = "PSI",
            lastDate = "Check Official OJAS Portal",
            vacancies = "12,472+ (Combined Cadre Reference)",
            eligibility = "Graduate (PSI) / 12th Pass (LRD) as per official Gujarat Government recruitment rules.",
            officialUrl = "https://ojas.gujarat.gov.in",
            officialSource = false,
            published = true
        ),
        RecruitmentNotice(
            id = "rec_gpsc_dyso",
            title = "GPSC Combined Competitive Examination (DySO / Police Inspector Reference)",
            department = "Gujarat Public Service Commission (GPSC)",
            advtNo = "GPSC/2026/ADV-14",
            examType = "GPSC",
            lastDate = "See Official GPSC Calendar",
            vacancies = "250+ (Gazetted Cadres)",
            eligibility = "Recognized Bachelor's Degree; age limits per official notification.",
            officialUrl = "https://gpsc.gujarat.gov.in",
            officialSource = true,
            published = true
        ),
        RecruitmentNotice(
            id = "rec_gsssb_cce",
            title = "GSSSB Combined Competitive Exam (CCE) Group A & B",
            department = "Gujarat Subordinate Service Selection Board",
            advtNo = "GSSSB/2026/212",
            examType = "GSSSB",
            lastDate = "See Official GSSSB Notice",
            vacancies = "4,300+ (Clerical & Admin)",
            eligibility = "Graduate with CCC / Computer proficiency as per rules.",
            officialUrl = "https://gsssb.gujarat.gov.in",
            officialSource = true,
            published = true
        )
    )

    val subscriptionPlans = listOf(
        SubscriptionPlan(
            id = "free",
            nameEn = "Free Cadet Plan",
            nameGu = "ફ્રી કેડેટ પ્લાન",
            priceInr = 0,
            originalPriceInr = 0,
            durationLabel = "Forever Free",
            badge = "DEMO",
            features = listOf(
                "20-Question Mega Demo Test & Solutions",
                "Basic Syllabus & Recruitment Alerts",
                "Limited AI Doubt Solver (5/day)",
                "Community Discussion (5 msgs/day)"
            )
        ),
        SubscriptionPlan(
            id = "monthly",
            nameEn = "Monthly Cadet Pro",
            nameGu = "માસિક કેડેટ પ્રો",
            priceInr = 199,
            originalPriceInr = 399,
            durationLabel = "30 Days",
            badge = null,
            features = listOf(
                "All PSI, LRD & Jail Sepoy Mock Tests",
                "Subject & Topic-wise Difficulty Drills",
                "Unlimited Gemini AI Doubt Solver + Photo OCR",
                "Premium PDF Notes & Full Leaderboard"
            ),
            playProductId = "gpa_pro_monthly"
        ),
        SubscriptionPlan(
            id = "quarterly",
            nameEn = "Quarterly Selection Batch",
            nameGu = "ત્રિમાસિક સિલેક્શન બેચ",
            priceInr = 499,
            originalPriceInr = 999,
            durationLabel = "90 Days",
            badge = "POPULAR",
            features = listOf(
                "Everything in Monthly Pro",
                "Previous Year Official Papers + Keys",
                "AI Physical Fitness Training Plans",
                "Priority Community Doubt Rooms"
            ),
            playProductId = "gpa_pro_quarterly"
        ),
        SubscriptionPlan(
            id = "yearly",
            nameEn = "Yearly Khaki Mission",
            nameGu = "વાર્ષિક ખાખી મિશન",
            priceInr = 1299,
            originalPriceInr = 2999,
            durationLabel = "365 Days",
            badge = "BEST VALUE",
            features = listOf(
                "Full Year Access: PSI + LRD + GPSC + GSSSB",
                "Offline-Ready Study Material Summaries",
                "Unlimited AI Image Question Solver",
                "100% Mock Test & Analytics Archive"
            ),
            playProductId = "gpa_pro_yearly"
        )
    )

    val sampleNotifications = listOf(
        com.example.model.AcademyNotification(
            id = "sample_welcome",
            title = "Welcome to Gujarat Police Academy",
            body = "Practice bilingual PSI & LRD mock tests, track physical running & long jump readiness, and stay updated with official recruitment notices.",
            category = "announcement",
            targetRoute = "tests",
            targetAudience = "all",
            priority = "normal",
            published = true,
            createdByUsername = "Academy Admin"
        )
    )
}
