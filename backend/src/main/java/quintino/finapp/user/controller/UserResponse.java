package quintino.finapp.user.controller;

import quintino.finapp.user.entity.User;

public record UserResponse(String name, String email) {

    static UserResponse from(User user) {
        return new UserResponse(user.getName(), user.getEmail());
    }

}
