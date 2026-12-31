package com.mediexplain.backend.mapper;

import com.mediexplain.backend.dto.UserPreferenceRequest;
import com.mediexplain.backend.dto.UserResponse;
import com.mediexplain.backend.entity.AppUser;
import com.mediexplain.backend.enums.Language;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse toResponse(AppUser user) {
        return new UserResponse(user.getId(), user.getPreferredLanguage().getCode(), user.getStatus());
    }

    public void applyPreferences(AppUser user, UserPreferenceRequest request) {
        user.setPreferredLanguage(Language.fromCode(request.preferredLanguage()));
    }
}
