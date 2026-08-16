package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.InteractiveBarChart
import com.example.ui.components.InteractiveLineChart
import com.example.ui.components.InteractivePieChart
import com.example.ui.viewmodel.CategorySummary
import com.example.ui.viewmodel.ExpenseViewModel
import com.example.ui.viewmodel.PeriodSummary
import com.example.ui.viewmodel.ReportType
import com.example.util.ExportUtils
import com.example.util.FormatUtils
import java.util.Calendar

@Composable
fun ReportsScreen(
    viewModel: ExpenseViewModel
) {
    val context = LocalContext.current
    val currencySymbol by viewModel.currency.collectAsStateWithLifecycle()
    val allExpenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val activeReportType by viewModel.activeReportType.collectAsStateWithLifecycle()

    // Filter expenses based on active report type
    val reportExpenses = remember(allExpenses, activeReportType) {
        val cal = Calendar.getInstance()
        when (activeReportType) {
            ReportType.DAILY -> {
                val start = FormatUtils.getStartOfDay(cal)
                val end = FormatUtils.getEndOfDay(cal)
                allExpenses.filter { it.timestampMillis in start..end }
            }
            ReportType.WEEKLY -> {
                val start = FormatUtils.getStartOfWeek(cal)
                val end = FormatUtils.getEndOfWeek(cal)
                allExpenses.filter { it.timestampMillis in start..end }
            }
            ReportType.MONTHLY -> {
                val start = FormatUtils.getStartOfMonth(cal)
                val end = FormatUtils.getEndOfMonth(cal)
                allExpenses.filter { it.timestampMillis in start..end }
            }
            ReportType.YEARLY -> {
                val start = FormatUtils.getStartOfYear(cal)
                val end = FormatUtils.getEndOfYear(cal)
                allExpenses.filter { it.timestampMillis in start..end }
            }
        }
    }

    val totalReportExpense = reportExpenses.sumOf { it.amount }

    // Category Summaries
    val categorySummaries = remember(reportExpenses) {
        val total = reportExpenses.sumOf { it.amount }
        if (total == 0.0) emptyList()
        else {
            reportExpenses.groupBy { it.category }
                .map { (cat, list) ->
                    val sum = list.sumOf { it.amount }
                    CategorySummary(cat, sum, (sum / total * 100).toFloat())
                }.sortedByDescending { it.totalAmount }
        }
    }

    // Period breakdown data for charts
    val periodSummaries = remember(allExpenses, activeReportType) {
        val cal = Calendar.getInstance()
        when (activeReportType) {
            ReportType.DAILY -> {
                // Hourly breakdown for today
                (0..23 step 3).map { hour ->
                    val label = String.format("%02d:00", hour)
                    val amt = allExpenses.filter {
                        val eCal = Calendar.getInstance().apply { timeInMillis = it.timestampMillis }
                        val isToday = FormatUtils.getStartOfDay() <= it.timestampMillis && it.timestampMillis <= FormatUtils.getEndOfDay()
                        isToday && eCal.get(Calendar.HOUR_OF_DAY) in hour..(hour + 2)
                    }.sumOf { it.amount }
                    PeriodSummary(label, amt)
                }
            }
            ReportType.WEEKLY -> {
                // Mon..Sun breakdown
                val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                days.mapIndexed { index, dayLabel ->
                    val tempCal = cal.clone() as Calendar
                    tempCal.firstDayOfWeek = Calendar.MONDAY
                    tempCal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY + index)
                    val dayStart = FormatUtils.getStartOfDay(tempCal)
                    val dayEnd = FormatUtils.getEndOfDay(tempCal)
                    val amt = allExpenses.filter { it.timestampMillis in dayStart..dayEnd }.sumOf { it.amount }
                    PeriodSummary(dayLabel, amt)
                }
            }
            ReportType.MONTHLY -> {
                // Weeks W1..W5; the last period includes every remaining day.
                (1..5).map { weekIndex ->
                    val amt = allExpenses.filter {
                        val eCal = Calendar.getInstance().apply { timeInMillis = it.timestampMillis }
                        val isThisMonth = eCal.get(Calendar.MONTH) == cal.get(Calendar.MONTH) && eCal.get(Calendar.YEAR) == cal.get(Calendar.YEAR)
                        val dayOfMonth = eCal.get(Calendar.DAY_OF_MONTH)
                        isThisMonth && (dayOfMonth in ((weekIndex - 1) * 7 + 1)..if (weekIndex == 5) 31 else weekIndex * 7)
                    }.sumOf { it.amount }
                    PeriodSummary("Wk $weekIndex", amt)
                }
            }
            ReportType.YEARLY -> {
                // Jan..Dec breakdown
                val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                monthNames.mapIndexed { mIndex, mName ->
                    val amt = allExpenses.filter {
                        val eCal = Calendar.getInstance().apply { timeInMillis = it.timestampMillis }
                        eCal.get(Calendar.YEAR) == cal.get(Calendar.YEAR) && eCal.get(Calendar.MONTH) == mIndex
                    }.sumOf { it.amount }
                    PeriodSummary(mName, amt)
                }
            }
        }
    }

    val reportDateRangeText = when (activeReportType) {
        ReportType.DAILY -> FormatUtils.getTodayDateString()
        ReportType.WEEKLY -> "Current Week"
        ReportType.MONTHLY -> FormatUtils.formatMonthYear(Calendar.getInstance())
        ReportType.YEARLY -> "Year ${Calendar.getInstance().get(Calendar.YEAR)}"
    }

    Scaffold { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Reports & Analytics",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Tab Bar Selector (Daily, Weekly, Monthly, Yearly)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    TabRow(
                        selectedTabIndex = activeReportType.ordinal,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        ReportType.entries.forEach { reportType ->
                            Tab(
                                selected = activeReportType == reportType,
                                onClick = { viewModel.activeReportType.value = reportType },
                                text = {
                                    Text(
                                        text = reportType.name,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (activeReportType == reportType) FontWeight.Bold else FontWeight.Normal
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("report_tab_${reportType.name}")
                            )
                        }
                    }
                }
            }

            // Total Expense Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "${activeReportType.name} TOTAL SPENDING",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = FormatUtils.formatAmount(totalReportExpense, currencySymbol),
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Period: $reportDateRangeText • ${reportExpenses.size} Transactions",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            // Export Actions Row (PDF and Excel/CSV)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            val pdf = ExportUtils.generatePdfReport(
                                context = context,
                                reportTitle = "${activeReportType.name} Report",
                                dateRangeText = reportDateRangeText,
                                currencySymbol = currencySymbol,
                                expenses = reportExpenses
                            )
                            if (pdf != null) {
                                ExportUtils.shareReportFile(context, pdf, "application/pdf")
                            } else {
                                Toast.makeText(context, "Failed to generate PDF", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_pdf_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "Export PDF",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF Report", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            val csv = ExportUtils.generateCsvReport(
                                context = context,
                                reportTitle = "${activeReportType.name} Report",
                                currencySymbol = currencySymbol,
                                expenses = reportExpenses
                            )
                            if (csv != null) {
                                ExportUtils.shareReportFile(context, csv, "text/csv")
                            } else {
                                Toast.makeText(context, "Failed to generate CSV/Excel", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_excel_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TableChart,
                            contentDescription = "Export Excel",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Excel (CSV)", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Interactive Category Pie Chart
            item {
                InteractivePieChart(
                    summaries = categorySummaries,
                    currencySymbol = currencySymbol
                )
            }

            // Interactive Bar or Line Chart based on Report Type
            item {
                if (activeReportType == ReportType.MONTHLY || activeReportType == ReportType.YEARLY) {
                    InteractiveLineChart(
                        periods = periodSummaries,
                        currencySymbol = currencySymbol,
                        title = "${activeReportType.name} Expense Trend"
                    )
                } else {
                    InteractiveBarChart(
                        periods = periodSummaries,
                        currencySymbol = currencySymbol,
                        title = "${activeReportType.name} Breakdown"
                    )
                }
            }
        }
    }
}
