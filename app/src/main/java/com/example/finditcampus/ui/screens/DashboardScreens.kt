
package com.example.finditcampus.ui.screens

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.finditcampus.data.model.CloudClaimRequest
import com.example.finditcampus.data.model.CloudItemReport
import com.example.finditcampus.data.model.UserProfile
import com.example.finditcampus.data.repository.CloudItemReportRepository
import com.example.finditcampus.data.repository.ClaimRequestRepository
import com.example.finditcampus.ui.theme.AppColors

@Composable
fun StudentDashboard(
    userProfile: UserProfile?,
    onLogout: () -> Unit,
    onReportLost: () -> Unit,
    onReportFound: () -> Unit,
    onViewLostItems: () -> Unit,
    onViewFoundItems: () -> Unit,
    onViewAllListings: () -> Unit,
    onOpenImageSearch: () -> Unit,
    onOpenClaimsChat: () -> Unit
) {
    val userName = userProfile?.name?.ifBlank { "Student" } ?: "Student"
    val collegeName = userProfile?.college?.ifBlank { "Your Campus" } ?: "Your Campus"
    val userId = userProfile?.uid ?: ""

    val reportRepository = remember { CloudItemReportRepository() }
    val claimRepository = remember { ClaimRequestRepository() }

    var stats by remember {
        mutableStateOf(StudentStats(0, 0, 0, 0))
    }

    var recentReports by remember {
        mutableStateOf<List<CloudItemReport>>(emptyList())
    }

    var recentClaims by remember {
        mutableStateOf<List<CloudClaimRequest>>(emptyList())
    }

    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(userId) {
        isLoading = true

        try {
            if (userId.isBlank()) {
                throw IllegalStateException("User profile not available.")
            }

            val allReports = reportRepository.getAllReports()

            val myReports = allReports.filter {
                it.userId == userId
            }

            val myLostReports = myReports.filter {
                it.type == "LOST"
            }

            val myFoundReports = myReports.filter {
                it.type == "FOUND"
            }

            val myClaims = claimRepository.getMyClaims()

            val pendingClaims = myClaims.filter {
                it.status == CloudClaimRequest.STATUS_PENDING
            }

            recentReports = myReports
                .sortedByDescending { it.createdAt }
                .take(3)

            recentClaims = myClaims
                .sortedByDescending { it.createdAt }
                .take(3)

            stats = StudentStats(
                totalReports = myReports.size,
                lostReports = myLostReports.size,
                foundReports = myFoundReports.size,
                pendingClaims = pendingClaims.size
            )

        } catch (e: Exception) {
            Log.e("StudentDashboard", "Failed to load dashboard data", e)
        } finally {
            isLoading = false
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DashboardHeader(
                subtitle = "STUDENT PORTAL",
                userName = userName,
                onLogout = onLogout
            )
        }

        item {
            GreetingSection(
                userName = userName,
                collegeName = collegeName
            )
        }

        item {
            if (isLoading) {
                StatsSkeleton()
            } else {
                StudentStatsCards(stats = stats)
            }
        }

        item {
            StudentWelcomeCard()
        }

        item {
            QuickActionsSection(
                onReportLost = onReportLost,
                onReportFound = onReportFound,
                onOpenImageSearch = onOpenImageSearch,
                onOpenClaimsChat = onOpenClaimsChat
            )
        }

        item {
            SectionHeader(
                title = "AI Smart Matching",
                action = "Explore",
                onActionClick = onViewAllListings
            )
        }

        item {
            AiMatchingCard(onClick = onViewAllListings)
        }

        item {
            SectionHeader(
                title = "My Recent Reports",
                action = "View All",
                onActionClick = onViewAllListings
            )
        }

        item {
            when {
                isLoading -> ReportCardSkeleton()

                recentReports.isEmpty() -> {
                    EmptyStateCard(
                        icon = "📋",
                        title = "No reports yet",
                        subtitle = "Report a lost or found item to get started.",
                        actionText = "Report Item",
                        onAction = onReportLost
                    )
                }

                else -> {
                    RecentReportsCarousel(
                        reports = recentReports,
                        onItemClick = { onViewAllListings() }
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "My Claims & Verification",
                action = "Open Chat",
                onActionClick = onOpenClaimsChat
            )
        }

        item {
            when {
                isLoading -> ClaimCardSkeleton()

                recentClaims.isEmpty() -> {
                    EmptyStateCard(
                        icon = "💬",
                        title = "No active claims",
                        subtitle = "Claim a found item or wait for someone to claim yours.",
                        actionText = "Browse Found Items",
                        onAction = onViewFoundItems
                    )
                }

                else -> {
                    RecentClaimsCarousel(
                        claims = recentClaims,
                        onItemClick = { onOpenClaimsChat() }
                    )
                }
            }
        }

        item {
            ExploreSection(
                onViewLostItems = onViewLostItems,
                onViewFoundItems = onViewFoundItems,
                onViewAllListings = onViewAllListings
            )
        }

        item {
            FooterText()
        }
    }
}

@Composable
fun StaffDashboard(
    userProfile: UserProfile?,
    onLogout: () -> Unit,
    onAddStaffItem: () -> Unit,
    onViewListings: () -> Unit,
    onManageClaims: () -> Unit
) {
    val staffName = userProfile?.name?.ifBlank { "Staff Member" } ?: "Staff Member"
    val collegeName = userProfile?.college?.ifBlank { "Department Portal" } ?: "Department Portal"
    val staffId = userProfile?.uid ?: ""

    val reportRepository = remember { CloudItemReportRepository() }
    val claimRepository = remember { ClaimRequestRepository() }

    var stats by remember {
        mutableStateOf(StaffStats(0, 0, 0, 0))
    }

    var recentDepartmentItems by remember {
        mutableStateOf<List<CloudItemReport>>(emptyList())
    }

    var pendingClaims by remember {
        mutableStateOf<List<CloudClaimRequest>>(emptyList())
    }

    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(staffId) {
        isLoading = true

        try {
            if (staffId.isBlank()) {
                throw IllegalStateException("Staff profile not available.")
            }

            val allReports = reportRepository.getAllReports()

            val deptReports = allReports.filter {
                it.source == "DEPARTMENT"
            }

            val studentReports = allReports.filter {
                it.source == "STUDENT"
            }

            val claims = claimRepository.getPendingClaims()

            recentDepartmentItems = deptReports
                .sortedByDescending { it.createdAt }
                .take(3)

            pendingClaims = claims
                .sortedByDescending { it.createdAt }
                .take(3)

            stats = StaffStats(
                departmentItems = deptReports.size,
                studentReports = studentReports.size,
                pendingClaims = claims.size,
                totalReports = allReports.size
            )

        } catch (e: Exception) {
            Log.e("StaffDashboard", "Failed to load dashboard data", e)
        } finally {
            isLoading = false
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DashboardHeader(
                subtitle = "STAFF PORTAL",
                userName = staffName,
                onLogout = onLogout
            )
        }

        item {
            GreetingSection(
                userName = staffName,
                collegeName = collegeName
            )
        }

        item {
            if (isLoading) {
                StaffStatsSkeleton()
            } else {
                StaffStatsCards(stats = stats)
            }
        }

        item {
            StaffWelcomeCard()
        }

        item {
            StaffQuickActionsSection(
                onAddStaffItem = onAddStaffItem,
                onViewListings = onViewListings,
                onManageClaims = onManageClaims
            )
        }

        item {
            SectionHeader(
                title = "Recent Department Items",
                action = "Manage All",
                onActionClick = onViewListings
            )
        }

        item {
            when {
                isLoading -> ReportCardSkeleton()

                recentDepartmentItems.isEmpty() -> {
                    EmptyStateCard(
                        icon = "📦",
                        title = "No department items yet",
                        subtitle = "Add found items received by the department.",
                        actionText = "Add Item",
                        onAction = onAddStaffItem
                    )
                }

                else -> {
                    RecentReportsCarousel(
                        reports = recentDepartmentItems,
                        onItemClick = { onViewListings() }
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Pending Claims to Review",
                action = "Manage All",
                onActionClick = onManageClaims
            )
        }

        item {
            when {
                isLoading -> ClaimCardSkeleton()

                pendingClaims.isEmpty() -> {
                    EmptyStateCard(
                        icon = "✅",
                        title = "No pending claims",
                        subtitle = "All caught up! No claims need review right now.",
                        actionText = "Manage Claims",
                        onAction = onManageClaims
                    )
                }

                else -> {
                    RecentClaimsCarousel(
                        claims = pendingClaims,
                        onItemClick = { onManageClaims() }
                    )
                }
            }
        }

        item {
            FooterText()
        }
    }
}

@Composable
private fun GreetingSection(
    userName: String,
    collegeName: String
) {
    Column {
        Text(
            text = "Hello, $userName!",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextPrimary
        )

        Spacer(modifier = Modifier.height(4.dp))

        Surface(
            color = AppColors.Secondary.copy(alpha = 0.12f),
            shape = RoundedCornerShape(20.dp)
        ) {
            Text(
                text = "🎓 $collegeName",
                color = AppColors.Secondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(
                    horizontal = 12.dp,
                    vertical = 4.dp
                )
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Let's reunite people with their belongings in your university.",
            color = AppColors.TextSecondary,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun StudentWelcomeCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                AppColors.Secondary,
                RoundedCornerShape(20.dp)
            )
            .padding(20.dp)
    ) {
        Text(
            text = "Lost something on campus?",
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Don't worry. Report it and let our smart AI system help you find it in your university.",
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 13.sp,
            lineHeight = 20.sp
        )

        Spacer(modifier = Modifier.height(15.dp))

        Text(
            text = "YOUR CAMPUS, CONNECTED.",
            color = Color.White,
            fontSize = 10.sp,
            letterSpacing = 1.5.sp
        )
    }
}

@Composable
private fun StaffWelcomeCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                AppColors.Secondary,
                RoundedCornerShape(20.dp)
            )
            .padding(20.dp)
    ) {
        Text(
            text = "Lost & Found Department",
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Keep track of received belongings, student reports and successful returns.",
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 13.sp,
            lineHeight = 20.sp
        )
    }
}

data class StudentStats(
    val totalReports: Int,
    val lostReports: Int,
    val foundReports: Int,
    val pendingClaims: Int
)

data class StaffStats(
    val departmentItems: Int,
    val studentReports: Int,
    val pendingClaims: Int,
    val totalReports: Int
)

@Composable
private fun StudentStatsCards(stats: StudentStats) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                title = "Total Reports",
                value = "${stats.totalReports}",
                icon = "📋",
                color = AppColors.Secondary
            )

            StatCard(
                title = "Lost Items",
                value = "${stats.lostReports}",
                icon = "🔍",
                color = Color(0xFFE57373)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                title = "Found Items",
                value = "${stats.foundReports}",
                icon = "📦",
                color = AppColors.Sage
            )

            StatCard(
                title = "Pending Claims",
                value = "${stats.pendingClaims}",
                icon = "💬",
                color = Color(0xFFFFB74D)
            )
        }
    }
}

@Composable
private fun StaffStatsCards(stats: StaffStats) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                title = "Total Reports",
                value = "${stats.totalReports}",
                icon = "📋",
                color = AppColors.Secondary
            )

            StatCard(
                title = "Dept. Items",
                value = "${stats.departmentItems}",
                icon = "🏢",
                color = AppColors.Sage
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                title = "Student Reports",
                value = "${stats.studentReports}",
                icon = "🎓",
                color = Color(0xFF64B5F6)
            )

            StatCard(
                title = "Pending Claims",
                value = "${stats.pendingClaims}",
                icon = "⏳",
                color = Color(0xFFFFB74D)
            )
        }
    }
}

@Composable
private fun RowScope.StatCard(
    title: String,
    value: String,
    icon: String,
    color: Color
) {
    Card(
        modifier = Modifier
            .weight(1f)
            .height(125.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        color.copy(alpha = 0.15f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = icon,
                    fontSize = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AppColors.TextPrimary
            )

            Text(
                text = title,
                fontSize = 10.sp,
                color = AppColors.TextSecondary,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatsSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCardSkeleton()
            StatCardSkeleton()
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCardSkeleton()
            StatCardSkeleton()
        }
    }
}

@Composable
private fun StaffStatsSkeleton() {
    StatsSkeleton()
}

@Composable
private fun RowScope.StatCardSkeleton() {
    Card(
        modifier = Modifier
            .weight(1f)
            .height(125.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        )
    }
}

@Composable
private fun QuickActionsSection(
    onReportLost: () -> Unit,
    onReportFound: () -> Unit,
    onOpenImageSearch: () -> Unit,
    onOpenClaimsChat: () -> Unit
) {
    Column {
        Text(
            text = "What would you like to do?",
            color = AppColors.TextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EnhancedActionCard(
                icon = "🔍",
                title = "Report Lost",
                description = "I lost something",
                accentColor = Color(0xFFE57373),
                onClick = onReportLost
            )

            EnhancedActionCard(
                icon = "📦",
                title = "Report Found",
                description = "I found something",
                accentColor = AppColors.Sage,
                onClick = onReportFound
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EnhancedActionCard(
                icon = "📷",
                title = "AI Visual Search",
                description = "Search with a photo",
                accentColor = Color(0xFF64B5F6),
                onClick = onOpenImageSearch
            )

            EnhancedActionCard(
                icon = "💬",
                title = "Claims & Chat",
                description = "Verify ownership",
                accentColor = Color(0xFFFFB74D),
                onClick = onOpenClaimsChat
            )
        }
    }
}

@Composable
private fun StaffQuickActionsSection(
    onAddStaffItem: () -> Unit,
    onViewListings: () -> Unit,
    onManageClaims: () -> Unit
) {
    Column {
        Text(
            text = "Department Actions",
            color = AppColors.TextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        StaffActionCard(
            icon = "📦",
            title = "Add Department Found Item",
            description = "Publish an item received by the department",
            accentColor = AppColors.Sage,
            onClick = onAddStaffItem
        )

        Spacer(modifier = Modifier.height(10.dp))

        StaffActionCard(
            icon = "📋",
            title = "Manage Inventory & Reports",
            description = "View and update campus listings",
            accentColor = Color(0xFF64B5F6),
            onClick = onViewListings
        )

        Spacer(modifier = Modifier.height(10.dp))

        StaffActionCard(
            icon = "🤝",
            title = "Manage Claims & Verification",
            description = "Review claims and speak with students",
            accentColor = Color(0xFFFFB74D),
            onClick = onManageClaims
        )
    }
}

@Composable
private fun RowScope.EnhancedActionCard(
    icon: String,
    title: String,
    description: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = modifier
            .weight(1f)
            .clickable { onClick() },
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        accentColor.copy(alpha = 0.15f),
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = icon,
                    fontSize = 24.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = AppColors.TextPrimary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = description,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = AppColors.TextSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "Open →",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor
                )
            }
        }
    }
}

@Composable
private fun ExploreSection(
    onViewLostItems: () -> Unit,
    onViewFoundItems: () -> Unit,
    onViewAllListings: () -> Unit
) {
    Column {
        SectionHeader(
            title = "Explore Campus Listings",
            action = "See all",
            onActionClick = onViewAllListings
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExploreCard(
                icon = "🧳",
                title = "Lost Items",
                description = "Find missing belongings",
                count = null,
                accentColor = Color(0xFFE57373),
                onClick = onViewLostItems
            )

            ExploreCard(
                icon = "🎒",
                title = "Found Items",
                description = "Browse reported items",
                count = null,
                accentColor = AppColors.Sage,
                onClick = onViewFoundItems
            )
        }
    }
}

@Composable
private fun RowScope.ExploreCard(
    icon: String,
    title: String,
    description: String,
    count: Int?,
    accentColor: Color,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .weight(1f)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        accentColor.copy(alpha = 0.15f),
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = icon,
                    fontSize = 21.sp
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    color = AppColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = description,
                    color = AppColors.TextSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )
            }

            if (count != null) {
                Surface(
                    color = accentColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = count.toString(),
                        color = accentColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(
                            horizontal = 10.dp,
                            vertical = 6.dp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentReportsCarousel(
    reports: List<CloudItemReport>,
    onItemClick: (CloudItemReport) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        reports.forEach { report ->
            ReportPreviewCard(
                report = report,
                onClick = { onItemClick(report) }
            )
        }
    }
}

@Composable
private fun ReportPreviewCard(
    report: CloudItemReport,
    onClick: () -> Unit
) {
    val isLost = report.type == "LOST"

    Card(
        modifier = Modifier
            .width(180.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp
                        )
                    )
                    .background(AppColors.Border),
                contentAlignment = Alignment.Center
            ) {
                if (!report.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = report.imageUrl,
                        contentDescription = "Photo of ${report.itemName}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = if (isLost) "🔍" else "📦",
                        fontSize = 32.sp
                    )
                }
            }

            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = report.category,
                        color = AppColors.TextSecondary,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isLost) {
                            Color(0xFFE57373).copy(alpha = 0.15f)
                        } else {
                            AppColors.Sage.copy(alpha = 0.15f)
                        }
                    ) {
                        Text(
                            text = if (isLost) "LOST" else "FOUND",
                            modifier = Modifier.padding(
                                horizontal = 8.dp,
                                vertical = 2.dp
                            ),
                            color = if (isLost) {
                                Color(0xFFE57373)
                            } else {
                                AppColors.Sage
                            },
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = report.itemName,
                    color = AppColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "📍 ${report.location}",
                    color = AppColors.TextSecondary,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "📅 ${report.date}",
                    color = AppColors.TextSecondary,
                    fontSize = 9.sp
                )
            }
        }
    }
}

@Composable
private fun RecentClaimsCarousel(
    claims: List<CloudClaimRequest>,
    onItemClick: (CloudClaimRequest) -> Unit
) {
    Column {
        claims.forEach { claim ->
            ClaimPreviewCard(
                claim = claim,
                onClick = { onItemClick(claim) }
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ClaimPreviewCard(
    claim: CloudClaimRequest,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = claim.itemName,
                    style = MaterialTheme.typography.titleSmall,
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                StatusChip(status = claim.status)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Claimant: ${claim.claimantName}",
                color = AppColors.TextSecondary,
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = claim.explanation,
                color = AppColors.TextPrimary,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "💬 Tap to open verification chat →",
                color = AppColors.Secondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EmptyStateCard(
    icon: String,
    title: String,
    subtitle: String,
    actionText: String,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = icon,
                fontSize = 36.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = title,
                color = AppColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = subtitle,
                color = AppColors.TextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.Secondary
                )
            ) {
                Text(
                    text = actionText,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ReportCardSkeleton() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(2) {
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(160.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = AppColors.Surface
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun ClaimCardSkeleton() {
    Column {
        repeat(2) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = AppColors.Surface
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

// ----------------------------------------------------
// SHARED COMPONENTS
// ----------------------------------------------------

@Composable
private fun DashboardHeader(
    subtitle: String,
    userName: String = "",
    onLogout: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "FINDIT",
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.sp,
                color = AppColors.TextPrimary
            )

            Text(
                text = "CAMPUS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 5.sp,
                color = AppColors.Secondary
            )

            Text(
                text = subtitle,
                fontSize = 9.sp,
                letterSpacing = 1.5.sp,
                color = AppColors.TextSecondary
            )
        }

        Column(
            horizontalAlignment = Alignment.End
        ) {
            if (userName.isNotBlank()) {
                Text(
                    text = userName,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary
                )
            }

            Text(
                text = "Logout",
                color = AppColors.Secondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable {
                    onLogout()
                }
            )
        }
    }
}

@Composable
private fun AiMatchingCard(
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        )
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        AppColors.Border,
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✦",
                    fontSize = 27.sp,
                    color = AppColors.Secondary
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "AI-Powered Matching",
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Discover possible matches for your lost items.",
                    color = AppColors.TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    action: String,
    onActionClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = AppColors.TextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            modifier = Modifier.weight(1f)
        )

        Text(
            text = action,
            color = AppColors.Secondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable {
                onActionClick()
            }
        )
    }
}

@Composable
private fun StaffActionCard(
    icon: String,
    title: String,
    description: String,
    accentColor: Color,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        )
    ) {
        Row(
            modifier = Modifier.padding(17.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        accentColor.copy(alpha = 0.15f),
                        RoundedCornerShape(13.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = icon,
                    fontSize = 23.sp
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    color = AppColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = description,
                    color = AppColors.TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }

            Text(
                text = "›",
                color = accentColor,
                fontSize = 26.sp
            )
        }
    }
}

@Composable
private fun StatusChip(status: String) {
    val (bgColor, textColor) = when (status) {
        CloudClaimRequest.STATUS_APPROVED -> Pair(
            AppColors.Sage.copy(alpha = 0.2f),
            AppColors.Sage
        )

        CloudClaimRequest.STATUS_REJECTED -> Pair(
            Color(0xFFFFEBEE),
            Color(0xFFC62828)
        )

        CloudClaimRequest.STATUS_COLLECTED -> Pair(
            AppColors.Secondary.copy(alpha = 0.2f),
            AppColors.Secondary
        )

        else -> Pair(
            AppColors.Border,
            AppColors.TextSecondary
        )
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = status,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 4.dp
            )
        )
    }
}

@Composable
fun FooterText() {
    Text(
        text = "FINDIT CAMPUS • LOST. FOUND. RECONNECTED.",
        color = AppColors.TextSecondary,
        fontSize = 9.sp,
        letterSpacing = 1.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        textAlign = TextAlign.Center
    )
}
