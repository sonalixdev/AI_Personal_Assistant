package com.sonali.aipersonalassistant.domain

object AssistantResponseHandler {

    fun getResponse(intent: String): String {

        return when (intent) {

            "GREETING" ->
                "Hello! 👋 How can I help you today?"

            "SET_REMINDER" ->
                "Sure! I can help you set a reminder. What would you like me to remind you about?"

            "CREATE_TASK" ->
                "Absolutely! Let's create a task. What task would you like to add?"

            "ASK_QUESTION" ->
                "That's an interesting question! Could you tell me a little more?"

            else ->
                "Sorry, I couldn't understand your request. Could you try again?"
        }
    }
}
