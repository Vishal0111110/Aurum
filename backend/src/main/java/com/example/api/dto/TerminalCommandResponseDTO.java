package com.example.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TerminalCommandResponseDTO {
    private boolean success;
    private String output;
    private Object data;
    private String screen;
    private List<String> suggestions;
}
