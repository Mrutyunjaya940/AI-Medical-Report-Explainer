package com.mediexplain.backend.mapper;

import com.mediexplain.backend.dto.ConsentRequest;
import com.mediexplain.backend.dto.ConsentResponse;
import com.mediexplain.backend.entity.ConsentEvent;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ConsentMapper {

    public ConsentEvent toEntity(UUID authenticatedUserId, ConsentRequest request) {
        ConsentEvent event = new ConsentEvent();
        event.setUserId(authenticatedUserId);
        event.setPurpose(request.purpose());
        event.setNoticeVersion(request.noticeVersion());
        event.setAction(request.action());
        return event;
    }

    public ConsentResponse toResponse(ConsentEvent event) {
        return new ConsentResponse(event.getId(), event.getPurpose(), event.getNoticeVersion(),
                event.getAction(), event.getOccurredAt());
    }
}
