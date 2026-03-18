package nr.dev.gawean

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.text.isDigitsOnly
import kotlinx.coroutines.launch
import nr.dev.gawean.ui.theme.GaweanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GaweanTheme {
                HttpClient.sharedPref = getSharedPreferences("app", MODE_PRIVATE)
                HttpClient.loadSavedJobs()
                var currScreen by remember { mutableStateOf("login") }
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val mod = Modifier.padding(innerPadding)
                    when (currScreen) {
                        "login" -> LoginScreen(
                            mod,
                            { currScreen = "home" },
                            { currScreen = "register" })

                        "register" -> RegisterScreen(mod, {currScreen = "login"})
                        "home" -> HomeScreen(mod, {currScreen = "login"})
                    }
                }
            }
        }
    }
}

@Composable
fun LoginScreen(modifier: Modifier, onLoginSuccess: () -> Unit, onRegister: () -> Unit) {
    var email by remember { mutableStateOf("") }
    val pass = remember { TextFieldState() }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var errMsg by remember { mutableStateOf("") }
    Column(modifier.padding(24.dp)) {
        Text("Gawe-an", fontSize = MaterialTheme.typography.headlineMedium.fontSize, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        Text("Email")
        OutlinedTextField(
            value = email,
            onValueChange = { str: String -> email = str },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Text("Password")
        PasswordField(pass, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        if(errMsg.isNotEmpty()) Text(errMsg, color = Color.Red, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(onClick = {
                errMsg = ""
                if (!email.contains('@')) {
                    errMsg = "Email not valid"
                    return@Button
                }
                if(pass.text.isEmpty()) {
                    errMsg = "Password is required"
                    return@Button
                }
                scope.launch {
                    loading = true
                    when (HttpClient.login(email, pass.text.toString())) {
                        200 -> onLoginSuccess()
                        else -> errMsg = "Login failed"
                    }
                    loading = false
                }
            }) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(24.dp), color = Color.White)
                    return@Button
                }
                Text("Login")
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Don't have an account?")
            TextButton(onClick = onRegister) {
                Text("Register Now")
            }
        }
    }
}

@Composable
fun RegisterScreen(modifier: Modifier, onLogin: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var phoneNum by remember { mutableStateOf("") }
    val pass = remember { TextFieldState() }
    val pass2 = remember { TextFieldState() }
    var loading by remember { mutableStateOf(false) }
    var errMsg by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    Column(modifier.padding(24.dp)) {
        Text("Gawe-an", fontSize = MaterialTheme.typography.headlineMedium.fontSize, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        Text("Full Name")
        OutlinedTextField(
            value = fullName,
            onValueChange = { str: String -> fullName = str },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Text("Email")
        OutlinedTextField(
            value = email,
            onValueChange = { str: String -> email = str },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Text("Phone Number")
        OutlinedTextField(
            value = phoneNum,
            onValueChange = { str: String -> phoneNum = str },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Text("Password")
        PasswordField(pass, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Text("Confirm Password")
        PasswordField(pass2, Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
        if(errMsg.isNotEmpty()) Text(errMsg, color = Color.Red, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(onClick = {
                errMsg = ""
                if (fullName.isBlank()) {
                    errMsg = "Full name is required"
                    return@Button
                }
                if (!email.contains('@')) {
                    errMsg = "Email not valid"
                    return@Button
                }
                if(!phoneNum.isDigitsOnly()) {
                    errMsg = "Phone number not valid"
                    return@Button
                }
                if(pass.text.length < 6) {
                    errMsg = "Password lentgh must be 6 characters or more"
                    return@Button
                }
                if(pass.text != pass2.text) {
                    errMsg = "Password confirmation must be same"
                    return@Button
                }
                scope.launch {
                    loading = true
                    when (HttpClient.register(fullName, email, phoneNum, pass.text.toString())) {
                        200 -> onLogin()
                        409 -> errMsg = "Email has been used"
                        else -> errMsg = "Register failed"
                    }
                    loading = false
                }
            }) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(24.dp), color = Color.White)
                    return@Button
                }
                Text("Register")
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Already have an account?")
            TextButton(onClick = onLogin) {
                Text("Login")
            }
        }
    }
}

@Composable
fun PasswordField(state: TextFieldState, modifier: Modifier) {
    BasicSecureTextField(
        state = state,
        modifier = modifier
            .border(
                1.dp, Color.Gray,
                RoundedCornerShape(8.dp)
            )
            .padding(12.dp, 16.dp)
    )
}