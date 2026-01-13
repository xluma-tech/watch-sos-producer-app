package com.soswatch.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : Activity() {

    private lateinit var contactText: TextView
    private lateinit var sosButton: Button

    private val allPermissions = arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.SEND_SMS
    )

    private val allPermissionsRequestCode = 100
    private val contactPickerRequestCode = 101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        contactText = findViewById(R.id.contactText)
        sosButton = findViewById(R.id.sosButton)

        findViewById<Button>(R.id.selectContactButton).setOnClickListener {
            showContactOptions()
        }

        sosButton.setOnClickListener {
            onSOSClicked()
        }

        updateContactDisplay()
        updateSOSButtonState()
        requestAllPermissions()
    }

    override fun onResume() {
        super.onResume()
        updateContactDisplay()
        updateSOSButtonState()
    }

    private fun requestAllPermissions() {
        val missing = allPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), allPermissionsRequestCode)
        }
    }

    private fun updateContactDisplay() {
        val contacts = TrustedContacts.getContacts(this)
        if (contacts.isEmpty()) {
            contactText.text = "No contacts (0/5)"
            contactText.setTextColor(0xFF888888.toInt())
        } else {
            contactText.text = "${contacts.size}/5 contacts"
            contactText.setTextColor(0xFF00FF00.toInt())
        }
    }

    private fun updateSOSButtonState() {
        val hasContacts = TrustedContacts.getContacts(this).isNotEmpty()
        sosButton.isEnabled = hasContacts
        sosButton.alpha = if (hasContacts) 1.0f else 0.5f
    }

    private fun showContactOptions() {
        val contacts = TrustedContacts.getContacts(this)
        val options = mutableListOf<String>()
        
        if (contacts.size < TrustedContacts.MAX_CONTACTS) {
            options.add("+ Pick from contacts")
            options.add("+ Enter manually")
        }
        contacts.forEachIndexed { i, c -> options.add("${i + 1}. ${c.name}") }

        AlertDialog.Builder(this)
            .setTitle("Trusted Contacts (${contacts.size}/5)")
            .setItems(options.toTypedArray()) { _, which ->
                val addOffset = if (contacts.size < TrustedContacts.MAX_CONTACTS) 2 else 0
                when {
                    which == 0 && addOffset == 2 -> openContactPicker()
                    which == 1 && addOffset == 2 -> showManualEntryDialog()
                    else -> showContactDetail(which - addOffset)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showContactDetail(index: Int) {
        val contacts = TrustedContacts.getContacts(this)
        if (index !in contacts.indices) return
        val contact = contacts[index]

        AlertDialog.Builder(this)
            .setTitle(contact.name)
            .setMessage(contact.number)
            .setPositiveButton("Remove") { _, _ ->
                TrustedContacts.removeContact(this, index)
                updateContactDisplay()
                updateSOSButtonState()
                Toast.makeText(this, "Contact removed", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openContactPicker() {
        try {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            if (intent.resolveActivity(packageManager) != null) {
                startActivityForResult(intent, contactPickerRequestCode)
            } else {
                Toast.makeText(this, "No contacts app found", Toast.LENGTH_SHORT).show()
                showManualEntryDialog()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Cannot open contacts", Toast.LENGTH_SHORT).show()
            showManualEntryDialog()
        }
    }

    private var selectedCountryCode = "+1" // Default to US

    private val countryCodes = listOf(
        "+1" to "US/CA",
        "+7" to "RU/KZ",
        "+20" to "EG",
        "+27" to "ZA",
        "+30" to "GR",
        "+31" to "NL",
        "+32" to "BE",
        "+33" to "FR",
        "+34" to "ES",
        "+36" to "HU",
        "+39" to "IT",
        "+40" to "RO",
        "+41" to "CH",
        "+43" to "AT",
        "+44" to "UK",
        "+45" to "DK",
        "+46" to "SE",
        "+47" to "NO",
        "+48" to "PL",
        "+49" to "DE",
        "+51" to "PE",
        "+52" to "MX",
        "+53" to "CU",
        "+54" to "AR",
        "+55" to "BR",
        "+56" to "CL",
        "+57" to "CO",
        "+58" to "VE",
        "+60" to "MY",
        "+61" to "AU",
        "+62" to "ID",
        "+63" to "PH",
        "+64" to "NZ",
        "+65" to "SG",
        "+66" to "TH",
        "+81" to "JP",
        "+82" to "KR",
        "+84" to "VN",
        "+86" to "CN",
        "+90" to "TR",
        "+91" to "IN",
        "+92" to "PK",
        "+93" to "AF",
        "+94" to "LK",
        "+95" to "MM",
        "+98" to "IR",
        "+212" to "MA",
        "+213" to "DZ",
        "+216" to "TN",
        "+218" to "LY",
        "+220" to "GM",
        "+221" to "SN",
        "+234" to "NG",
        "+254" to "KE",
        "+255" to "TZ",
        "+256" to "UG",
        "+260" to "ZM",
        "+263" to "ZW",
        "+351" to "PT",
        "+352" to "LU",
        "+353" to "IE",
        "+354" to "IS",
        "+358" to "FI",
        "+370" to "LT",
        "+371" to "LV",
        "+372" to "EE",
        "+380" to "UA",
        "+381" to "RS",
        "+385" to "HR",
        "+386" to "SI",
        "+420" to "CZ",
        "+421" to "SK",
        "+852" to "HK",
        "+853" to "MO",
        "+855" to "KH",
        "+856" to "LA",
        "+880" to "BD",
        "+886" to "TW",
        "+960" to "MV",
        "+961" to "LB",
        "+962" to "JO",
        "+963" to "SY",
        "+964" to "IQ",
        "+965" to "KW",
        "+966" to "SA",
        "+967" to "YE",
        "+968" to "OM",
        "+971" to "AE",
        "+972" to "IL",
        "+973" to "BH",
        "+974" to "QA",
        "+975" to "BT",
        "+976" to "MN",
        "+977" to "NP",
        "+992" to "TJ",
        "+993" to "TM",
        "+994" to "AZ",
        "+995" to "GE",
        "+996" to "KG",
        "+998" to "UZ"
    )

    private fun showManualEntryDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 10)
        }

        val nameInput = EditText(this).apply {
            hint = "Name"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            setSingleLine()
        }

        val phoneRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val countryButton = Button(this).apply {
            text = selectedCountryCode
            setOnClickListener { showCountryCodePicker(this) }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val numberInput = EditText(this).apply {
            hint = "Phone number"
            inputType = InputType.TYPE_CLASS_PHONE
            setSingleLine()
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        phoneRow.addView(countryButton)
        phoneRow.addView(numberInput)

        layout.addView(nameInput)
        layout.addView(phoneRow)

        AlertDialog.Builder(this)
            .setTitle("Add Contact")
            .setView(layout)
            .setPositiveButton("Add") { _, _ ->
                val name = nameInput.text.toString().trim()
                val localNumber = numberInput.text.toString().trim().replace("[^0-9]".toRegex(), "")
                val fullNumber = selectedCountryCode + localNumber

                when {
                    name.isEmpty() -> Toast.makeText(this, "Enter a name", Toast.LENGTH_SHORT).show()
                    localNumber.length < 5 -> Toast.makeText(this, "Enter valid number", Toast.LENGTH_SHORT).show()
                    !isValidInternationalNumber(fullNumber) -> Toast.makeText(this, "Invalid phone number", Toast.LENGTH_SHORT).show()
                    else -> {
                        val contact = Contact(name, fullNumber)
                        if (TrustedContacts.addContact(this, contact)) {
                            Toast.makeText(this, "Added: $name", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this, "Already added or max reached", Toast.LENGTH_SHORT).show()
                        }
                        updateContactDisplay()
                        updateSOSButtonState()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showCountryCodePicker(button: Button) {
        val displayList = countryCodes.map { "${it.first} ${it.second}" }.toTypedArray()
        
        AlertDialog.Builder(this)
            .setTitle("Select Country")
            .setItems(displayList) { _, which ->
                selectedCountryCode = countryCodes[which].first
                button.text = selectedCountryCode
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun isValidInternationalNumber(number: String): Boolean {
        // Must start with + and have 7-15 digits after it (E.164 standard)
        if (!number.startsWith("+")) return false
        val digits = number.substring(1)
        return digits.length in 7..15 && digits.all { it.isDigit() }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == contactPickerRequestCode && resultCode == RESULT_OK) {
            data?.data?.let { uri -> addContactFromUri(uri) }
        }
    }

    private fun addContactFromUri(uri: Uri) {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        try {
            contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val numberIndex = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    
                    val name = cursor.getString(nameIndex) ?: "Unknown"
                    val number = cursor.getString(numberIndex)
                        ?.replace("[^+0-9]".toRegex(), "")
                    
                    if (number.isNullOrEmpty()) {
                        Toast.makeText(this, "No phone number found", Toast.LENGTH_SHORT).show()
                        return
                    }

                    val contact = Contact(name, number)
                    if (TrustedContacts.addContact(this, contact)) {
                        Toast.makeText(this, "Added: $name", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "Already added or max reached", Toast.LENGTH_SHORT).show()
                    }
                    updateContactDisplay()
                    updateSOSButtonState()
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to add contact", Toast.LENGTH_SHORT).show()
        }
    }

    private fun onSOSClicked() {
        val contacts = TrustedContacts.getContacts(this)
        if (contacts.isEmpty()) {
            Toast.makeText(this, "Add at least one contact", Toast.LENGTH_SHORT).show()
            return
        }

        val hasCamera = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val hasLocation = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (!hasCamera || !hasLocation) {
            Toast.makeText(this, "Grant Camera and Location permissions", Toast.LENGTH_SHORT).show()
            requestAllPermissions()
            return
        }

        startActivity(Intent(this, SOSStreamActivity::class.java))
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == allPermissionsRequestCode) {
            val granted = grantResults.count { it == PackageManager.PERMISSION_GRANTED }
            if (granted > 0) {
                Toast.makeText(this, "Permissions: $granted/${permissions.size}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
