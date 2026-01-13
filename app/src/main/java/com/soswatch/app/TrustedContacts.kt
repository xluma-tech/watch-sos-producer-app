package com.soswatch.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Contact(val name: String, val number: String)

object TrustedContacts {
    private const val PREFS_NAME = "trusted_contacts_prefs"
    private const val KEY_CONTACTS = "contacts"
    const val MAX_CONTACTS = 5

    fun getContacts(context: Context): List<Contact> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_CONTACTS, "[]") ?: "[]"
        return try {
            val array = JSONArray(json)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                Contact(obj.getString("name"), obj.getString("number"))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveContacts(context: Context, contacts: List<Contact>) {
        val array = JSONArray()
        contacts.take(MAX_CONTACTS).forEach { contact ->
            array.put(JSONObject().apply {
                put("name", contact.name)
                put("number", contact.number)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CONTACTS, array.toString())
            .apply()
    }

    fun addContact(context: Context, contact: Contact): Boolean {
        val contacts = getContacts(context).toMutableList()
        if (contacts.size >= MAX_CONTACTS) return false
        if (contacts.any { it.number == contact.number }) return false
        contacts.add(contact)
        saveContacts(context, contacts)
        return true
    }

    fun removeContact(context: Context, index: Int) {
        val contacts = getContacts(context).toMutableList()
        if (index in contacts.indices) {
            contacts.removeAt(index)
            saveContacts(context, contacts)
        }
    }
}
