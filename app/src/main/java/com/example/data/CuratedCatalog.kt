package com.example.data

import com.example.model.GoalCategory
import com.example.model.ResourceItem
import com.example.model.ResourceKind

data class GoalTemplatePlan(
    val category: GoalCategory,
    val sampleTitle: String,
    val goalTag: String,
    val successMeasure: String,
    val monthlyMilestone: String,
    val weeklyTasks: List<String>,
    val dailyAction: String,
    val recoveryAction: String
)

object CuratedCatalog {
    fun templateFor(category: GoalCategory): GoalTemplatePlan = when (category) {
        GoalCategory.CAREER -> GoalTemplatePlan(
            category = category,
            sampleTitle = "Land an IT Support role",
            goalTag = "IT Support",
            successMeasure = "Complete core certification prep and submit 20 targeted applications",
            monthlyMilestone = "Finish IT troubleshooting core module & update CV",
            weeklyTasks = listOf(
                "Complete 2 hands-on networking & OS labs",
                "Tailor CV and apply to 3 entry-level support roles"
            ),
            dailyAction = "Practice 15 IT troubleshooting flashcards or lab exercises",
            recoveryAction = "Review 3 key IT support terms in 5 minutes"
        )
        GoalCategory.BUSINESS -> GoalTemplatePlan(
            category = category,
            sampleTitle = "Grow small business monthly customers",
            goalTag = "Customer Growth",
            successMeasure = "Reach 25 repeat customers with consistent weekly outreach",
            monthlyMilestone = "Build simple catalog & follow-up list for 30 leads",
            weeklyTasks = listOf(
                "Reach out to 5 past or potential customers",
                "Post 2 product or service proof updates"
            ),
            dailyAction = "Follow up with 1 customer or lead with a clear offer",
            recoveryAction = "Send 1 quick check-in message to a loyal customer"
        )
        GoalCategory.EDUCATION -> GoalTemplatePlan(
            category = category,
            sampleTitle = "Pass upcoming certification exam",
            goalTag = "Exam Prep",
            successMeasure = "Score 85%+ across three timed practice exams",
            monthlyMilestone = "Complete syllabus domains 1–3 with summary notes",
            weeklyTasks = listOf(
                "Take 1 timed practice quiz and review mistakes",
                "Summarize 2 study chapters into flashcards"
            ),
            dailyAction = "Complete 25 minutes of focused study + 10 practice questions",
            recoveryAction = "Read 1 page of summary notes to keep momentum"
        )
        GoalCategory.FITNESS -> GoalTemplatePlan(
            category = category,
            sampleTitle = "Build a consistent 4-week movement routine",
            goalTag = "Active Routine",
            successMeasure = "Complete 20 active movement sessions over the next 30 days",
            monthlyMilestone = "Complete 16 structured movement sessions without injury",
            weeklyTasks = listOf(
                "Complete 3 strength or brisk cardio sessions",
                "Prep workout clothes & water bottle the night before"
            ),
            dailyAction = "Move intentionally for 20 minutes (walk, stretch, or bodyweight)",
            recoveryAction = "Do a 5-minute mobility stretch right after waking up"
        )
        GoalCategory.FINANCE -> GoalTemplatePlan(
            category = category,
            sampleTitle = "Build an emergency savings buffer",
            goalTag = "Emergency Fund",
            successMeasure = "Save a dedicated 1-month essentials buffer consistently",
            monthlyMilestone = "Track 100% of spending and automate weekly transfers",
            weeklyTasks = listOf(
                "Audit weekly expenses and trim 1 non-essential cost",
                "Transfer weekly savings target to separate account"
            ),
            dailyAction = "Log today's expenses and verify budget balance",
            recoveryAction = "Review yesterday's receipts in 3 minutes"
        )
        GoalCategory.PERSONAL_GROWTH -> GoalTemplatePlan(
            category = category,
            sampleTitle = "Build a distraction-free morning focus habit",
            goalTag = "Deep Focus",
            successMeasure = "Protect 45 minutes of screen-free focus 5 days a week",
            monthlyMilestone = "Complete 20 mornings of focused priority work",
            weeklyTasks = listOf(
                "Plan top 3 weekly priorities every Sunday",
                "Keep phone out of reach during first 45 minutes"
            ),
            dailyAction = "Spend 25 uninterrupted minutes on your top priority before social apps",
            recoveryAction = "Write down your single top priority for tomorrow in 2 minutes"
        )
        GoalCategory.CREATIVE -> GoalTemplatePlan(
            category = category,
            sampleTitle = "Publish a 4-piece creative portfolio",
            goalTag = "Portfolio Sprint",
            successMeasure = "Finish and publish 4 polished projects or articles",
            monthlyMilestone = "Draft, edit, and ship 2 complete portfolio pieces",
            weeklyTasks = listOf(
                "Complete 1 rough draft or design iteration",
                "Ask 1 peer for constructive feedback"
            ),
            dailyAction = "Create for 25 minutes without editing yourself",
            recoveryAction = "Jot down 3 fresh ideas or rough sketches in 5 minutes"
        )
    }

    val starterResources: List<ResourceItem> = listOf(
        ResourceItem(
            id = "curated_it_support_guide",
            title = "Entry-Level IT Support Roadmap & Lab Guide",
            description = "Structured skills checklist covering hardware, OS troubleshooting, ticketing systems, and networking basics.",
            category = GoalCategory.CAREER.name,
            resourceType = "GUIDE",
            kind = ResourceKind.RESOURCE.name,
            link = "https://roadmap.sh",
            locationRelevance = "Online",
            published = true
        ),
        ResourceItem(
            id = "curated_lagos_tech_meetup",
            title = "Lagos Tech & Career Builders Meetup",
            description = "Monthly peer networking, CV clinics, and employer Q&A for early-career tech and IT support talent in Lagos.",
            category = GoalCategory.CAREER.name,
            resourceType = "MEETUP",
            kind = ResourceKind.OPPORTUNITY.name,
            link = "https://www.meetup.com",
            locationRelevance = "Lagos",
            published = true
        ),
        ResourceItem(
            id = "curated_cv_template",
            title = "ATS-Friendly Career Switcher CV Template",
            description = "Clean one-page resume template built to highlight transferable skills, certifications, and hands-on projects.",
            category = GoalCategory.CAREER.name,
            resourceType = "TEMPLATE",
            kind = ResourceKind.RESOURCE.name,
            link = "https://docs.google.com",
            locationRelevance = "Online",
            published = true
        ),
        ResourceItem(
            id = "curated_google_it_cert",
            title = "IT Support Professional Certificate & Scholarship Info",
            description = "Self-paced career certificate with hands-on troubleshooting labs and financial aid options.",
            category = GoalCategory.EDUCATION.name,
            resourceType = "COURSE",
            kind = ResourceKind.OPPORTUNITY.name,
            link = "https://www.coursera.org/professional-certificates/google-it-support",
            locationRelevance = "Online",
            published = true
        ),
        ResourceItem(
            id = "curated_sme_tracker",
            title = "Small Business Weekly Sales & Follow-Up Checklist",
            description = "Simple weekly outreach checklist for tracking customer leads, referrals, and repeat orders.",
            category = GoalCategory.BUSINESS.name,
            resourceType = "CHECKLIST",
            kind = ResourceKind.RESOURCE.name,
            link = "https://www.score.org",
            locationRelevance = "Lagos",
            published = true
        ),
        ResourceItem(
            id = "curated_grant_fellowship",
            title = "Africa Entrepreneurship & SME Micro-Grant Directory",
            description = "Curated opportunities for founders seeking seed grants, business mentorship, and pitch workshops.",
            category = GoalCategory.BUSINESS.name,
            resourceType = "GRANT",
            kind = ResourceKind.OPPORTUNITY.name,
            link = "https://www.tonyelumelufoundation.org",
            locationRelevance = "Lagos",
            published = true
        ),
        ResourceItem(
            id = "curated_budget_template",
            title = "50/30/20 Savings & Weekly Cashflow Worksheet",
            description = "Practical spreadsheet framework to track daily expenses and protect your emergency buffer.",
            category = GoalCategory.FINANCE.name,
            resourceType = "TEMPLATE",
            kind = ResourceKind.RESOURCE.name,
            link = "https://www.khanacademy.org/college-careers-more/personal-finance",
            locationRelevance = "Online",
            published = true
        ),
        ResourceItem(
            id = "curated_fitness_starter",
            title = "20-Minute Zero-Equipment Starter Routine",
            description = "Low-impact strength and mobility video guide designed for busy schedules and small spaces.",
            category = GoalCategory.FITNESS.name,
            resourceType = "VIDEO",
            kind = ResourceKind.RESOURCE.name,
            link = "https://www.nhs.uk/live-well/exercise/",
            locationRelevance = "Online",
            published = true
        ),
        ResourceItem(
            id = "curated_focus_guide",
            title = "Sunday Weekly Review & Reset Framework",
            description = "Three-question reflection method to spot blockers early and adjust next week's actions.",
            category = GoalCategory.PERSONAL_GROWTH.name,
            resourceType = "ARTICLE",
            kind = ResourceKind.RESOURCE.name,
            link = "https://todoist.com/productivity-methods/weekly-review",
            locationRelevance = "Online",
            published = true
        ),
        ResourceItem(
            id = "curated_creative_community",
            title = "Creators & Portfolio Critique Workshop",
            description = "Bi-weekly online critique session where writers and designers share work-in-progress.",
            category = GoalCategory.CREATIVE.name,
            resourceType = "WORKSHOP",
            kind = ResourceKind.OPPORTUNITY.name,
            link = "https://www.eventbrite.com",
            locationRelevance = "Online",
            published = true
        )
    )
}
