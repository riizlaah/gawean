package nr.dev.gawean

import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateListOf
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.OffsetDateTime

data class HttpReq(
    val url: String,
    val method: String = "GET",
    val body: String = "",
    val headers: Map<String, String> = emptyMap(),
    val timeout: Int = 10000
)

data class HttpRes(
    val code: Int,
    val body: String? = null,
    val bytes: ByteArray? = null,
    val headers: Map<String, List<String>> = emptyMap(),
    val errors: String? = null
)

data class Job(
    val id: Int,
    val name: String,
    val company: Company,
    val locationType: String,
    val locationRegion: String,
    val yearOfExperience: String,
    val quota: Int,
    val responsibilities: String = "",
    val qualifications: String = "",
    val softSkills: String = ""
)

data class Company(
    val name: String,
    val overview: String = ""
)

data class JobApplication(
    val id: Int,
    val applicationDate: OffsetDateTime,
    val job: Job,
    val status: String
)

data class User(
    val id: Int,
    val email: String,
    val fullName: String,
    val phoneNumber: String,
    val role: String,
    val profilePicture: String
)

object HttpClient {
    val addr = "http://10.0.2.2:5000/"

    lateinit var sharedPref: SharedPreferences

    val savedJobIds = mutableStateListOf<Int>()

    val appliedJobs = mutableStateListOf<Int>()

    fun send(req: HttpReq, getByte: Boolean = false): HttpRes {
        val conn = URL(req.url).openConnection() as HttpURLConnection
        return try {
            conn.requestMethod = req.method
            conn.readTimeout = req.timeout
            conn.connectTimeout = req.timeout
            req.headers.forEach { (key, value) -> conn.setRequestProperty(key, value) }
            if(req.body.isNotEmpty() && req.method in listOf("POST", "PUT", "PATCH")) {
                conn.doOutput = true
                conn.getOutputStream().buffered().use { it.write(req.body.toByteArray()) }
            }
            conn.connect()
            val code = conn.responseCode
            val body = if(getByte) {
                null
            } else {
                if(code in 200..299) {
                    conn.getInputStream().bufferedReader().use { it.readText() }
                } else {
                    conn.errorStream?.bufferedReader()?.use { it.readText() }
                }
            }
            val bytes = if(getByte) {
                if(code in 200..299) {
                    conn.getInputStream().buffered().use { it.readBytes() }
                } else {
                    conn.errorStream?.buffered()?.use { it.readBytes() }
                }
            } else {
                null
            }
            HttpRes(
                code,
                body,
                bytes,
                conn.headerFields
            )
        } catch (e: Exception) {
            HttpRes(
                code = -1,
                errors = e.message ?: "Network error"
            )
        } finally {
            conn.disconnect()
        }
    }

    suspend fun jsonReq(url: String, body: String = "", method: String = "POST"): HttpRes {
        return withContext(Dispatchers.IO) {
            send(HttpReq(url, method, body, headers = mapOf("content-type" to "application/json")))
        }
    }

    suspend fun login(email: String, password: String): Int {
        val body = """{
  "email": "$email",
  "password": "$password"
}"""
        val res = jsonReq(addr + "api/auth", body)
        println(res)
        return res.code
    }

    suspend fun register(fullName: String, email: String, phoneNumber: String, password: String): Int {
        val body = """{
  "fullname": "$fullName",
  "email": "$email",
  "phoneNumber": "$phoneNumber",
  "password": "$password",
  "confirmPassword": "$password"
}"""
        val res = jsonReq(addr + "api/register", body)
        return res.code
    }

    fun parseJob(obj: JSONObject): Job {
        return Job(
            obj.getInt("id"),
            obj.getString("name"),
            Company(obj.getJSONObject("company").getString("name")),
            obj.getString("locationType"),
            obj.getString("locationRegion"),
            obj.getString("yearOfExperience"),
            obj.getInt("quota"),
        )
    }

    suspend fun getJobs(search: String = "", locationType: String = "All"): List<Job> {
        var url = addr + "api/jobs"
        if(search.isNotBlank()) {
            url += "?search=" + URLEncoder.encode(search, "UTF-8")
            if(locationType != "All") url += "&location=" + locationType
        }
        else {
            if(locationType != "All") url += "?location=" + locationType
        }
        val res = jsonReq(url, method = "GET")
        println(res)
        if(res.code != 200 || res.body.isNullOrEmpty()) return emptyList()
        val jsonArr = JSONObject(res.body).getJSONArray("data")
        val arr = mutableListOf<Job>()
        for(i in 0 until jsonArr.length()) {
            val obj = jsonArr.getJSONObject(i)
            arr.add(parseJob(obj))
        }
        return arr
    }

    suspend fun getAppliedJobs(): List<JobApplication> {
        val res = jsonReq(addr + "api/job-applications", method = "GET")
        if(res.code != 200 || res.body.isNullOrEmpty()) return emptyList()
        val jsonArr = JSONObject(res.body).getJSONArray("data")
        val arr = mutableListOf<JobApplication>()
        for(i in 0 until jsonArr.length()) {
            val obj = jsonArr.getJSONObject(i)
            val job = parseJob(obj.getJSONObject("job"))
            if(!appliedJobs.contains(job.id)) appliedJobs.add(job.id)
            arr.add(JobApplication(
                obj.getInt("id"),
                OffsetDateTime.parse(obj.getString("applicationDate")),
                job,
                obj.getString("status")
            ))
        }
        return arr
    }

    suspend fun getJobById(id: Int): Job? {
        val res = jsonReq(addr + "api/jobs/$id", method = "GET")
        if(res.code != 200 || res.body == null) return null
        val obj = JSONObject(res.body).getJSONObject("data")
        return Job(
            obj.getInt("id"),
            obj.getString("name"),
            Company(obj.getJSONObject("company").getString("name"), obj.getJSONObject("company").getString("overview")),
            obj.getString("locationType"),
            obj.getString("locationRegion"),
            obj.getString("yearOfExperience"),
            obj.getInt("quota"),
            obj.getString("responsibilities"),
            obj.getString("qualifications"),
            obj.getString("softSkills"),
        )
    }

    suspend fun applyJob(id: Int): Boolean {
        if(appliedJobs.contains(id)) return false
        if(jsonReq(addr + "api/jobs/$id/apply").code == 200) {
            appliedJobs.add(id)
            return true
        }
        return false
    }

    suspend fun me(): User? {
        val res = jsonReq(addr + "api/me", method = "GET")
        if(res.code != 200 || res.body.isNullOrEmpty()) return null
        val obj = JSONObject(res.body).getJSONObject("data")
        return User(
            obj.getInt("id"),
            obj.getString("email"),
            obj.getString("fullname"),
            obj.getString("phoneNumber"),
            obj.getString("role"),
            obj.getString("profilePicture"),
        )
    }

    fun loadSavedJobs() {
        val str = sharedPref.getString("jobIds", "-1") ?: "-1"
        if(str == "-1") sharedPref.edit { putString("jobIds", "") }
        if(str.isBlank()) return
        val arr = str.split(',').map { it.toInt() }
        savedJobIds.clear()
        savedJobIds.addAll(arr)
    }

    fun saveJobs() {
        val str = savedJobIds.joinToString(",")
        sharedPref.edit {
            putString("jobIds", str)
        }
    }
}
