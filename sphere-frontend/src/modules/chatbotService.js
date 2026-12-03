import api from "./api";

export async function getChatbotMessages(before, signal) {
    const response = await api.get("/api/chatbot/messages", { params: { before }, signal });
    return response.data;
}

export async function sendChatbotMessage(requestId, content) {
    const response = await api.post("/api/chatbot/messages", { requestId, content }, { timeout: 70000 });
    return response.data;
}
