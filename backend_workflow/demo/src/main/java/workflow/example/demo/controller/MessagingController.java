package workflow.example.demo.controller;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import workflow.example.demo.model.dto.api.ApiDtos.ChatUserResponse;
import workflow.example.demo.model.dto.api.ApiDtos.ConversationResponse;
import workflow.example.demo.model.dto.api.ApiDtos.DirectConversationRequest;
import workflow.example.demo.model.dto.api.ApiDtos.MessageResponse;
import workflow.example.demo.model.dto.api.ApiDtos.MessageUpsertRequest;
import workflow.example.demo.service.MessagingService;

/**
 * Contrôleur REST de la messagerie instantanée accessible à tous les rôles authentifiés
 * (CEO, Chef, Employé, Stagiaire, Freelance), isolé par entreprise.
 */
@RestController
@RequestMapping("/api/messages")
public class MessagingController {

    private final MessagingService messagingService;

    public MessagingController(MessagingService messagingService) {
        this.messagingService = messagingService;
    }

    @GetMapping("/conversations")
    public List<ConversationResponse> conversations() {
        return messagingService.getConversationsForCurrentUser();
    }

    @GetMapping("/contacts")
    public List<ChatUserResponse> contacts() {
        return messagingService.listAvailableContacts();
    }

    @PostMapping("/conversations/direct")
    public ConversationResponse openDirect(@RequestBody DirectConversationRequest request) {
        return messagingService.openOrCreateDirectConversation(request == null ? null : request.recipientId());
    }

    @PostMapping("/conversations/{id}/messages")
    public MessageResponse sendMessage(
            @PathVariable Long id,
            @Valid @RequestBody MessageUpsertRequest request) {
        return messagingService.sendMessage(id, request.text());
    }

    @PatchMapping("/conversations/{id}/read")
    public void markRead(@PathVariable Long id) {
        messagingService.markConversationAsRead(id);
    }
}
