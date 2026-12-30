package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KidzoAdminBg
import com.example.ui.theme.KidzoAdminLine
import com.example.ui.theme.KidzoCobalt
import com.example.ui.theme.KidzoInk
import com.example.ui.theme.KidzoInkMuted
import com.example.ui.theme.KidzoSkyTint
import com.example.ui.theme.KidzoSosRed
import com.example.ui.theme.KidzoWarmCard

@Composable
fun SchoolRegistrationScreen(
    email: String,
    initialAdminName: String,
    isSubmitting: Boolean,
    errorMessage: String?,
    onSubmit: (
        schoolName: String,
        appDisplayName: String,
        area: String,
        address: String,
        adminName: String,
        phone: String,
    ) -> Unit,
    onSignOut: () -> Unit,
) {
    var schoolName by rememberSaveable { mutableStateOf("") }
    var appDisplayName by rememberSaveable { mutableStateOf("") }
    var area by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var adminName by rememberSaveable { mutableStateOf(initialAdminName) }
    var phone by rememberSaveable { mutableStateOf("") }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    val displayedError = validationError ?: errorMessage

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(KidzoSkyTint.copy(alpha = 0.65f), KidzoAdminBg)),
            )
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = KidzoWarmCard,
                border = BorderStroke(1.5.dp, KidzoAdminLine),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(KidzoSkyTint.copy(alpha = 0.8f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.School,
                            contentDescription = "School Registration",
                            tint = KidzoCobalt,
                            modifier = Modifier.size(34.dp),
                        )
                    }

                    Text(
                        text = "School Registration",
                        style = MaterialTheme.typography.headlineMedium,
                        color = KidzoCobalt,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Complete your school details once to create your isolated Kidzo workspace. All fields are required.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KidzoInk.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                    )

                    val focusManager = LocalFocusManager.current
                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = KidzoInk,
                        unfocusedTextColor = KidzoInk,
                        disabledTextColor = KidzoInk.copy(alpha = 0.78f),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        disabledContainerColor = KidzoAdminBg.copy(alpha = 0.65f),
                        focusedBorderColor = KidzoCobalt,
                        unfocusedBorderColor = KidzoAdminLine,
                        disabledBorderColor = KidzoAdminLine,
                        focusedLabelColor = KidzoCobalt,
                        unfocusedLabelColor = KidzoInkMuted,
                        disabledLabelColor = KidzoInkMuted,
                        focusedPlaceholderColor = KidzoInkMuted,
                        unfocusedPlaceholderColor = KidzoInkMuted,
                        disabledPlaceholderColor = KidzoInkMuted.copy(alpha = 0.7f),
                        focusedLeadingIconColor = KidzoCobalt,
                        unfocusedLeadingIconColor = KidzoCobalt,
                        disabledLeadingIconColor = KidzoCobalt.copy(alpha = 0.7f),
                        cursorColor = KidzoCobalt,
                    )

                    OutlinedTextField(
                        value = schoolName,
                        onValueChange = {
                            schoolName = it
                            validationError = null
                        },
                        label = { Text("School Name *") },
                        placeholder = { Text("e.g. Sunrise Public School") },
                        leadingIcon = {
                            Icon(Icons.Filled.School, contentDescription = null, tint = KidzoCobalt)
                        },
                        singleLine = true,
                        enabled = !isSubmitting,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                        ),
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_school_name_input"),
                    )

                    OutlinedTextField(
                        value = appDisplayName,
                        onValueChange = {
                            appDisplayName = it
                            validationError = null
                        },
                        label = { Text("App Display Name for School *") },
                        placeholder = { Text("Shown below Kidzo in the header") },
                        leadingIcon = {
                            Icon(Icons.Filled.Badge, contentDescription = null, tint = KidzoCobalt)
                        },
                        singleLine = true,
                        enabled = !isSubmitting,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                        ),
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_app_display_name_input"),
                    )

                    OutlinedTextField(
                        value = area,
                        onValueChange = {
                            area = it
                            validationError = null
                        },
                        label = { Text("Area *") },
                        placeholder = { Text("e.g. Madhapur") },
                        leadingIcon = {
                            Icon(Icons.Filled.LocationCity, contentDescription = null, tint = KidzoCobalt)
                        },
                        singleLine = true,
                        enabled = !isSubmitting,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                        ),
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_area_input"),
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = {
                            address = it
                            validationError = null
                        },
                        label = { Text("Address *") },
                        placeholder = { Text("Street, landmark, city, pincode") },
                        leadingIcon = {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = KidzoCobalt)
                        },
                        minLines = 2,
                        maxLines = 3,
                        enabled = !isSubmitting,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                        ),
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_address_input"),
                    )

                    OutlinedTextField(
                        value = adminName,
                        onValueChange = {
                            adminName = it
                            validationError = null
                        },
                        label = { Text("Admin Name *") },
                        leadingIcon = {
                            Icon(Icons.Filled.Person, contentDescription = null, tint = KidzoCobalt)
                        },
                        singleLine = true,
                        enabled = !isSubmitting,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                        ),
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_admin_name_input"),
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            phone = it
                            validationError = null
                        },
                        label = { Text("Phone Number *") },
                        placeholder = { Text("e.g. 9876543210") },
                        leadingIcon = {
                            Icon(Icons.Filled.Phone, contentDescription = null, tint = KidzoCobalt)
                        },
                        singleLine = true,
                        enabled = !isSubmitting,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() },
                        ),
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_phone_input"),
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("Email (from Google account) *") },
                        leadingIcon = {
                            Icon(Icons.Filled.Email, contentDescription = null, tint = KidzoCobalt.copy(alpha = 0.7f))
                        },
                        trailingIcon = {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = "Locked to signed-in Google email",
                                tint = KidzoInk.copy(alpha = 0.45f),
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_email_input"),
                    )

                    if (displayedError != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, KidzoSosRed.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reg_error_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = KidzoSosRed,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = displayedError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KidzoSosRed,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            val sName = schoolName.trim()
                            val dName = appDisplayName.trim()
                            val sArea = area.trim()
                            val sAddress = address.trim()
                            val aName = adminName.trim()
                            val sPhone = phone.trim()
                            val error = when {
                                sName.isEmpty() -> "Please enter the School Name."
                                dName.isEmpty() -> "Please enter the App Display Name for the school."
                                dName.length > 80 -> "App Display Name must be 80 characters or fewer."
                                sArea.isEmpty() -> "Please enter the Area."
                                sAddress.isEmpty() -> "Please enter the Address."
                                aName.isEmpty() -> "Please enter the Admin Name."
                                sPhone.length < 5 -> "Please enter a valid Phone Number."
                                email.isBlank() -> "Google email is missing. Please sign in again."
                                else -> null
                            }
                            if (error != null) {
                                validationError = error
                            } else {
                                validationError = null
                                onSubmit(sName, dName, sArea, sAddress, aName, sPhone)
                            }
                        },
                        enabled = !isSubmitting,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = KidzoCobalt),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("reg_submit_button"),
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Registering school…", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Text("Register School & Open Dashboard", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        enabled = !isSubmitting,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reg_sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign out", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
