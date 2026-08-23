package org.dogathon.fosterflow.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.dogathon.fosterflow.domain.SignUpRequest
import org.dogathon.fosterflow.domain.UserRole
import org.dogathon.fosterflow.ui.theme.Amber
import org.dogathon.fosterflow.ui.theme.Cream
import org.dogathon.fosterflow.ui.theme.Forest

@Composable
fun AuthScreen(
    busy: Boolean,
    onLogin: (String, String) -> Unit,
    onSignUp: (SignUpRequest) -> Unit,
) {
    var createAccount by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("San Francisco") }
    var postalCode by remember { mutableStateOf("94118") }
    var capacity by remember { mutableIntStateOf(1) }
    var acceptsSmall by remember { mutableStateOf(true) }
    var acceptsMedium by remember { mutableStateOf(true) }
    var acceptsLarge by remember { mutableStateOf(false) }
    var acceptsMedical by remember { mutableStateOf(false) }
    var residentDogs by remember { mutableStateOf(false) }
    var residentCats by remember { mutableStateOf(false) }
    var children by remember { mutableStateOf(false) }
    var transport by remember { mutableStateOf(true) }

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Forest, shape = RoundedCornerShape(18.dp)) {
                    Text("🐾", modifier = Modifier.padding(13.dp), style = MaterialTheme.typography.headlineSmall)
                }
                Column(Modifier.padding(start = 12.dp)) {
                    Text(
                        "FosterFlow",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = Forest,
                    )
                    Text("The right home, right when it matters.", color = MaterialTheme.colorScheme.outline)
                }
            }
        }

        item {
            Surface(
                color = Forest,
                shape = RoundedCornerShape(28.dp),
            ) {
                Column(Modifier.padding(22.dp)) {
                    Text("🐕  DOGATHON MVP", color = Amber, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (createAccount) "Join the foster network" else "Welcome back",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                    )
                    Text(
                        if (createAccount) {
                            "Create a location-minimizing demo profile and make your availability count."
                        } else {
                            "Coordinate pets, homes, matches, and active placements in one place."
                        },
                        color = Color.White.copy(alpha = .8f),
                    )
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryOrOutlineButton(
                    primary = !createAccount,
                    text = "Sign in",
                    onClick = { createAccount = false },
                    modifier = Modifier.weight(1f),
                )
                PrimaryOrOutlineButton(
                    primary = createAccount,
                    text = "Create account",
                    onClick = { createAccount = true },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (createAccount) {
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item {
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (createAccount) {
            item { SectionHeading("Your foster profile", "Only your approximate service area is shown") }
            item {
                Text("Service area", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("San Francisco", "Oakland", "Berkeley", "Daly City", "San Jose").forEach {
                        ChoiceChip(it, city == it) { city = it }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = postalCode,
                    onValueChange = { postalCode = it.take(5) },
                    label = { Text("ZIP code") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Foster capacity", fontWeight = FontWeight.Bold)
                        Text("Maximum pets at one time", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { capacity = (capacity - 1).coerceAtLeast(1) }) { Text("−") }
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) {
                        Text("$capacity", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { capacity = (capacity + 1).coerceAtMost(5) }) { Text("+") }
                }
            }
            item {
                Text("Dog sizes you can foster", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChoiceChip("Small", acceptsSmall) { acceptsSmall = !acceptsSmall }
                    ChoiceChip("Medium", acceptsMedium) { acceptsMedium = !acceptsMedium }
                    ChoiceChip("Large", acceptsLarge) { acceptsLarge = !acceptsLarge }
                }
            }
            item {
                Surface(color = Color.White, shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        LabeledCheckbox("I can support medical needs", acceptsMedical) { acceptsMedical = it }
                        LabeledCheckbox("Resident dog(s)", residentDogs) { residentDogs = it }
                        LabeledCheckbox("Resident cat(s)", residentCats) { residentCats = it }
                        LabeledCheckbox("Children in household", children) { children = it }
                        LabeledCheckbox("I have transport", transport) { transport = it }
                    }
                }
            }
        }

        item {
            Button(
                enabled = !busy,
                onClick = {
                    if (createAccount) {
                        onSignUp(
                            SignUpRequest(
                                name = name,
                                email = email,
                                password = password,
                                role = UserRole.FOSTER,
                                city = city,
                                postalCode = postalCode,
                                maxPets = capacity,
                                acceptsSmall = acceptsSmall,
                                acceptsMedium = acceptsMedium,
                                acceptsLarge = acceptsLarge,
                                acceptsMedicalNeeds = acceptsMedical,
                                hasResidentDogs = residentDogs,
                                hasResidentCats = residentCats,
                                hasChildren = children,
                                hasTransport = transport,
                            ),
                        )
                    } else {
                        onLogin(email, password)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 15.dp),
            ) {
                Text(if (createAccount) "Create my profile" else "Sign in", fontWeight = FontWeight.Bold)
            }
        }

        if (!createAccount) {
            item {
                Surface(color = Color.White, shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Judge-ready demo", fontWeight = FontWeight.Bold, color = Forest)
                        Text(
                            "Try both sides of the shelter-to-foster workflow.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            enabled = !busy,
                            onClick = { onLogin("demo@fosterflow.org", "demo1234") },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Enter as shelter coordinator") }
                        Text(
                            "demo@fosterflow.org · demo1234",
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 7.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            enabled = !busy,
                            onClick = { onLogin("foster@fosterflow.org", "foster1234") },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Enter as foster home") }
                        Text(
                            "foster@fosterflow.org · foster1234",
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 7.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Hackathon prototype: accounts and fictional demo records stay on this device. Do not enter real foster addresses or medical data.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}
