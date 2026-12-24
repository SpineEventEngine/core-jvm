/*
 * Copyright 2026 CodeMatters, Lda.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under
 * the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific language governing permissions
 * and limitations under the License.
 */

package io.spine.server.entity.given.entity;

import io.spine.core.UserId;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.test.user.ChooseDayOfBirth;
import io.spine.test.user.DayOfBirthChosen;
import io.spine.test.user.SignUpUser;
import io.spine.test.user.User;
import io.spine.test.user.UserSignedUp;

public final class UserAggregate extends Aggregate<UserId, User, User.Builder> {

    @Assign
    UserSignedUp handle(SignUpUser command) {
        var event = UserSignedUp
                .newBuilder()
                .setId(command.getId())
                .build();
        builder().setId(event.getId());
        return event;
    }

    @Assign
    DayOfBirthChosen handle(ChooseDayOfBirth command) {
        var event = DayOfBirthChosen
                .newBuilder()
                .setId(command.getId())
                .setDayOfBirth(command.getDayOfBirth())
                .build();
        builder().setDateOfBirth(event.getDayOfBirth());
        return event;
    }
}
