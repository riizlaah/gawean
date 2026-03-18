package nr.dev.gawean

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(modifier: Modifier, onLogout: () -> Unit) {
    var search by remember { mutableStateOf("") }
    val filters = listOf("All", "Onsite", "Remote")
    var selectedFilter by remember { mutableStateOf(filters[0]) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedJob by remember { mutableStateOf<Job?>(null) }
    val jobs = remember { mutableStateListOf<Job>() }
    val allJobs = remember { mutableStateListOf<Job>() }
    val tabs = listOf("Explore", "My Job", "Profile")

    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (jobs.isEmpty()) {
            jobs.clear()
            jobs.addAll(HttpClient.getJobs())
            allJobs.addAll(jobs)
        }
    }

    LaunchedEffect(search) {
        delay(750)
        jobs.clear()
        jobs.addAll(HttpClient.getJobs(search, selectedFilter))
    }
    LaunchedEffect(selectedFilter) {
        jobs.clear()
        jobs.addAll(HttpClient.getJobs(search, selectedFilter))
    }

    Column(modifier) {
        if(selectedJob != null) {
            var selectedSecTab by remember { mutableIntStateOf(0) }
            val secTabs = listOf("About Company", "About Job")
            var loading by remember { mutableStateOf(false) }
            val isSaved by remember { derivedStateOf { HttpClient.savedJobIds.contains(selectedJob!!.id) } }

            Column(Modifier.fillMaxSize().padding(24.dp)) {
                TextButton(onClick = {selectedJob = null}) {
                    Icon(painterResource(R.drawable.arrow_back), contentDescription = "Back")
                    Text("Back")
                }
                Spacer(Modifier.height(12.dp))
                Text(selectedJob!!.name, fontSize = MaterialTheme.typography.titleLarge.fontSize, fontWeight = FontWeight.Bold)
                Text(selectedJob!!.company.name)
                Spacer(Modifier.height(24.dp))
                Text("${selectedJob!!.locationType} (${selectedJob!!.locationRegion})")
                Text("Min. ${selectedJob!!.yearOfExperience} years of experience")
                Spacer(Modifier.height(12.dp))
                SecondaryTabRow(selectedSecTab) {
                    secTabs.forEachIndexed({i, s ->
                        Tab(selectedSecTab == i, onClick = {selectedSecTab = i}) {
                            Text(s)
                        }
                    })
                }
                Column(Modifier.weight(1f).padding(12.dp),) {
                    when(selectedSecTab) {
                        0 -> {
                            Text("Company Overview")
                            Spacer(Modifier.height(12.dp))
                            Text(selectedJob!!.company.overview)
                        }
                        1 -> {
                            Text("Key Responsibilities")
                            Spacer(Modifier.height(12.dp))
                            Text(selectedJob!!.responsibilities)
                            Spacer(Modifier.height(24.dp))
                            Text("Required Qualifications")
                            Spacer(Modifier.height(12.dp))
                            Text(selectedJob!!.qualifications)
                            Spacer(Modifier.height(24.dp))
                            Text("Soft Skills")
                            Spacer(Modifier.height(12.dp))
                            Text(selectedJob!!.softSkills)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = {
                        scope.launch {
                            loading = true
                            HttpClient.applyJob(selectedJob!!.id)
                            loading = false
                        }
                    }, modifier = Modifier.weight(1f)) {
                        if(loading) CircularProgressIndicator(Modifier.size(32.dp))
                        Text("Apply")

                    }
                    IconButton(
                        onClick = {}, modifier = Modifier
                            .size(36.dp)
                            .clip(
                                CircleShape
                            )
                            .padding(8.dp)
                            .background(MaterialTheme.colorScheme.primary),
                        colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
                    ) {
                        Icon(
                            painterResource(R.drawable.share),
                            contentDescription = "share",
                        )
                    }
                    //?
                    IconButton(
                        onClick = {
                            if(!isSaved) {
                                HttpClient.savedJobIds.add(selectedJob!!.id)
                            } else {
                                HttpClient.savedJobIds.remove(selectedJob!!.id)
                            }
                            HttpClient.saveJobs()
                        }, modifier = Modifier
                            .size(36.dp)
                            .border(1.dp, if(isSaved) Color.Transparent else Color.Gray, CircleShape)
                            .clip(
                                CircleShape
                            )
                            .padding(8.dp)
                            .background(if(isSaved) MaterialTheme.colorScheme.primary else Color.Transparent),
                        colors = IconButtonDefaults.iconButtonColors(contentColor = if(isSaved) Color.White else Color.Gray),
                    ) {
                        Icon(
                            painterResource(if(isSaved) R.drawable.bookmark_filled else R.drawable.outline_bookmark),
                            contentDescription = "bookmark"
                        )
                    }
                }
            }
            return@Column
        }
        when(selectedTab) {
            0 -> {
                Column(
                    Modifier
                        .weight(1f)
                        .padding(24.dp)
                ) {
                    Text(
                        "Explore",
                        fontSize = MaterialTheme.typography.titleLarge.fontSize,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("Search your dream job here")
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "search") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filters) { item ->
                            if (item == selectedFilter) {
                                Button(onClick = {}) {
                                    Text(item)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { selectedFilter = item },
                                    border = BorderStroke(1.dp, Color.Gray),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Gray)
                                ) {
                                    Text(item)
                                }
                            }
                        }
                    }
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(jobs) { job ->
                            var loading by remember { mutableStateOf(false) }
                            val isSaved by remember { derivedStateOf { HttpClient.savedJobIds.contains(job.id) } }
                            Column(Modifier
                                .fillMaxWidth()
                                .shadow(2.dp, RoundedCornerShape(12.dp))
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .padding(12.dp)
                                .clickable(onClick = {
                                    scope.launch {
                                        selectedJob = HttpClient.getJobById(job.id)
                                    }
                                })
                            ) {
                                Text(job.name, fontWeight = FontWeight.Bold)
                                Text(job.company.name)
                                Spacer(Modifier.height(24.dp))
                                Text("${job.locationType} (${job.locationRegion})")
                                Text("Min. ${job.yearOfExperience} years of experience")
                                Spacer(Modifier.height(12.dp))
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Button(onClick = {
                                        scope.launch {
                                            loading = true
                                            HttpClient.applyJob(job.id)
                                            loading = false
                                        }
                                    }, modifier = Modifier.weight(1f)) {
                                        if(loading) CircularProgressIndicator(Modifier.size(32.dp))
                                        Text("Apply")
                                    }
                                    Spacer(Modifier.width(20.dp))
                                    //?
                                    IconButton(
                                        onClick = {
                                            if(!isSaved) {
                                                HttpClient.savedJobIds.add(job.id)
                                            } else {
                                                HttpClient.savedJobIds.remove(job.id)
                                            }
                                            HttpClient.saveJobs()
                                        }, modifier = Modifier
                                            .size(36.dp)
                                            .border(1.dp, if(isSaved) Color.Transparent else Color.Gray, CircleShape)
                                            .clip(
                                                CircleShape
                                            )
                                            .padding(8.dp)
                                            .background(if(isSaved) MaterialTheme.colorScheme.primary else Color.Transparent),
                                        colors = IconButtonDefaults.iconButtonColors(contentColor = if(isSaved) Color.White else Color.Gray),
                                    ) {
                                        Icon(
                                            painterResource(if(isSaved) R.drawable.bookmark_filled else R.drawable.outline_bookmark),
                                            contentDescription = "bookmark"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                var selectedSecTab by remember { mutableIntStateOf(0) }
                val secTabs = listOf("Saved Jobs", "Applications List")

                Column(Modifier
                    .weight(1f)
                    .padding(24.dp)
                ) {
                    Text("My Job", fontSize = MaterialTheme.typography.titleLarge.fontSize, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    SecondaryTabRow(selectedSecTab) {
                        secTabs.forEachIndexed({i, s ->
                            Tab(selectedSecTab == i, onClick = {selectedSecTab = i}, modifier = Modifier.padding(12.dp)) {
                                Text(s)
                            }
                        })
                    }
                    when(selectedSecTab) {
                        0 -> {
                            val savedJobs = allJobs.filter { HttpClient.savedJobIds.contains(it.id) }
                            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(savedJobs) { job ->
                                    var loading by remember { mutableStateOf(false) }
                                    val isSaved by remember { derivedStateOf { HttpClient.savedJobIds.contains(job.id) } }
                                    Column(Modifier
                                        .fillMaxWidth()
                                        .shadow(2.dp, RoundedCornerShape(12.dp))
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White)
                                        .padding(12.dp)
                                        .clickable(onClick = {
                                            scope.launch {
                                                selectedJob = HttpClient.getJobById(job.id)
                                            }
                                        })
                                    ) {
                                        Text(job.name, fontWeight = FontWeight.Bold)
                                        Text(job.company.name)
                                        Spacer(Modifier.height(24.dp))
                                        Text("${job.locationType} (${job.locationRegion})")
                                        Text("Min. ${job.yearOfExperience} years of experience")
                                        Spacer(Modifier.height(12.dp))
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Button(onClick = {
                                                scope.launch {
                                                    loading = true
                                                    HttpClient.applyJob(job.id)
                                                    loading = false
                                                }
                                            }, modifier = Modifier.weight(1f)) {
                                                if(loading) CircularProgressIndicator(Modifier.size(32.dp))
                                                Text("Apply")
                                            }
                                            Spacer(Modifier.width(20.dp))
                                            //?
                                            IconButton(
                                                onClick = {
                                                    if(!isSaved) {
                                                        HttpClient.savedJobIds.add(job.id)
                                                    } else {
                                                        HttpClient.savedJobIds.remove(job.id)
                                                    }
                                                    HttpClient.saveJobs()
                                                }, modifier = Modifier
                                                    .size(36.dp)
                                                    .border(1.dp, if(isSaved) Color.Transparent else Color.Gray, CircleShape)
                                                    .clip(
                                                        CircleShape
                                                    )
                                                    .padding(8.dp)
                                                    .background(if(isSaved) MaterialTheme.colorScheme.primary else Color.Transparent),
                                                colors = IconButtonDefaults.iconButtonColors(contentColor = if(isSaved) Color.White else Color.Gray),
                                            ) {
                                                Icon(
                                                    painterResource(if(isSaved) R.drawable.bookmark_filled else R.drawable.outline_bookmark),
                                                    contentDescription = "bookmark"
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        1 -> {
                            val appliedJobs = remember { mutableStateListOf<JobApplication>() }
                            LaunchedEffect(Unit) {
                                appliedJobs.clear()
                                appliedJobs.addAll(HttpClient.getAppliedJobs())
                            }
                            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(appliedJobs) { jobApp ->
                                    val job = jobApp.job
                                    Column(Modifier
                                        .fillMaxWidth()
                                        .shadow(2.dp, RoundedCornerShape(12.dp))
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White)
                                        .padding(12.dp)
                                        .clickable(onClick = {
                                            scope.launch {
                                                selectedJob = HttpClient.getJobById(job.id)
                                            }
                                        })
                                    ) {
                                        Text(job.name, fontWeight = FontWeight.Bold)
                                        Text(job.company.name)
                                        Spacer(Modifier.height(24.dp))
                                        Text("${job.locationType} (${job.locationRegion})")
                                        Text("Min. ${job.yearOfExperience} years of experience")
                                        Spacer(Modifier.height(12.dp))
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Button(onClick = {

                                            }, modifier = Modifier.weight(1f)) {
                                                Text(when(jobApp.status) {
                                                    "Applied" -> "Waiting for confirmation"
                                                    else -> jobApp.status
                                                })
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                var user by remember { mutableStateOf<User?>(null) }
                LaunchedEffect(Unit) {
                    user = HttpClient.me()
                }
                Column(Modifier
                    .weight(1f)
                    .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if(user != null) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(92.dp).background(Color.White)) {
                                val initial = user!!.fullName.split(' ')
                                    .joinToString("") { it.first().uppercase() }
                                Text(initial, fontSize = MaterialTheme.typography.headlineSmall.fontSize, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(user!!.fullName, fontSize = MaterialTheme.typography.titleLarge.fontSize, fontWeight = FontWeight.SemiBold)
                            Text(user!!.email, color = Color.Gray)
                            Text(user!!.phoneNumber, color = Color.Gray)
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                    Button(onClick = onLogout) {
                        Text("Logout")
                    }

                }
            }
        }
        PrimaryTabRow(selectedTab, modifier = Modifier.padding(12.dp)) {
            tabs.forEachIndexed({ idx, s ->
                Tab(
                    selectedTab == idx,
                    onClick = { selectedTab = idx }
                ) {
                    Text(s)
                }
            })
        }
    }
}