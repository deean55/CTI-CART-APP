package com.example.cti_cart.ui.screens

import com.example.cti_cart.ui.designsystem.rememberShakeState
import androidx.compose.runtime.mutableIntStateOf
import android.app.Activity
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Sms
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.CtiButtonStyle
import com.example.cti_cart.ui.designsystem.CtiPasswordField
import com.example.cti_cart.ui.designsystem.CtiTextField
import com.example.cti_cart.ui.theme.CtiTheme
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import com.example.cti_cart.R
import com.google.android.gms.auth.api.signin.*
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.*
import androidx.compose.ui.res.stringResource
// Test change for feature branch
@Composable
fun LoginScreen(navController: NavController) {

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val loginShake = rememberShakeState()
    var flashEmail by remember { mutableIntStateOf(0) }
    var flashPassword by remember { mutableIntStateOf(0) }

    val context = LocalContext.current

    val googleSignInOptions = GoogleSignInOptions.Builder(
        GoogleSignInOptions.DEFAULT_SIGN_IN
    )
        .requestIdToken(stringResource(id = R.string.default_web_client_id))
        .requestEmail()
        .build()

    val googleSignInClient = GoogleSignIn.getClient(context, googleSignInOptions)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->

        if (result.resultCode == Activity.RESULT_OK) {

            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)

            try {
                val account = task.getResult(ApiException::class.java)

                // 🔥 DEBUG LOG
                Log.d("GOOGLE_LOGIN", "ID TOKEN: ${account.idToken}")

                if (account.idToken == null) {
                    Toast.makeText(
                        context,
                        "ID Token is NULL → Check Web Client ID",
                        Toast.LENGTH_LONG
                    ).show()
                    return@rememberLauncherForActivityResult
                }

                firebaseAuthWithGoogle(account.idToken!!, navController)

            } catch (e: ApiException) {

                Log.e("GOOGLE_LOGIN", "Google sign in failed", e)

                Toast.makeText(
                    context,
                    "Google Sign-In failed: ${e.statusCode}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    AuthScaffold(
        title = "Welcome back",
        subtitle = "Log in to see RFQs, quotes and chats.",
        onBack = if (navController.previousBackStackEntry != null) {
            { navController.popBackStack() }
        } else null,
        footer = {
            TextButton(onClick = { navController.navigate("register") }) {
                Text(
                    "New here? Create an account",
                    color = CtiTheme.colors.accentOnSurface,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    ) {

        CtiTextField(
            value = email,
            onValueChange = { email = it },
            label = "Email",
            leadingIcon = Icons.Filled.Email,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
            flashKey = flashEmail
        )

        CtiPasswordField(
            value = password,
            onValueChange = { password = it },
            label = "Password",
            leadingIcon = Icons.Filled.Lock,
            flashKey = flashPassword,
            modifier = Modifier.fillMaxWidth()
        )

        CtiButton(
            text = "Log in",
            onClick = {

                if (email.isBlank() || password.isBlank()) {
                    Toast.makeText(
                        context,
                        "Enter email and password",
                        Toast.LENGTH_SHORT
                    ).show()
                    loginShake.shake()
                    if (email.isBlank()) flashEmail++ else flashPassword++
                    return@CtiButton
                }

                FirebaseAuth.getInstance()
                    .signInWithEmailAndPassword(email.trim(), password)
                    .addOnCompleteListener { task ->

                        if (task.isSuccessful) {

                            navigateAfterAuth(navController, "login")

                        } else {

                            Toast.makeText(
                                context,
                                "Login failed: ${task.exception?.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
            },
            shake = loginShake,
            modifier = Modifier.fillMaxWidth()
        )

        OrDivider("or continue with")

        CtiButton(
            text = "Phone OTP",
            icon = Icons.Filled.Sms,
            style = CtiButtonStyle.Secondary,
            onClick = {
                navController.navigate("otp")
            },
            modifier = Modifier.fillMaxWidth()
        )

        CtiButton(
            text = "Google account",
            icon = Icons.Filled.AccountCircle,
            style = CtiButtonStyle.Secondary,
            onClick = {
                launcher.launch(googleSignInClient.signInIntent)
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

fun firebaseAuthWithGoogle(idToken: String, navController: NavController) {

    val context = navController.context
    val credential = GoogleAuthProvider.getCredential(idToken, null)

    FirebaseAuth.getInstance()
        .signInWithCredential(credential)
        .addOnCompleteListener { task ->

            if (task.isSuccessful) {

                Log.d("FIREBASE_AUTH", "SUCCESS")

                Toast.makeText(
                    context,
                    "Google Login Success",
                    Toast.LENGTH_SHORT
                ).show()

                navigateAfterAuth(navController, "login")

            } else {

                Log.e("FIREBASE_AUTH", "FAILED", task.exception)

                Toast.makeText(
                    context,
                    "Firebase failed: ${task.exception?.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
}