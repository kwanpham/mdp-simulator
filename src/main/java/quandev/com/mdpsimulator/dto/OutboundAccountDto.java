package quandev.com.mdpsimulator.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class OutboundAccountDto {

    private String account;
    private String name;
    private String settlementStatus;
    private String de039;
}
