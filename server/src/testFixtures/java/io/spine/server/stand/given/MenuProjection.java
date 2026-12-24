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

package io.spine.server.stand.given;

import io.spine.core.Subscribe;
import io.spine.server.projection.Projection;
import io.spine.test.stand.DishAdded;
import io.spine.test.stand.DishRemoved;
import io.spine.test.stand.Menu;
import io.spine.test.stand.MenuId;

public final class MenuProjection
        extends Projection<MenuId, Menu, Menu.Builder> {

    public static final String UUID_COLUMN = "uuid";

    @Subscribe
    void on(DishAdded event) {
        builder().addDish(event.getDish())
                 .setUuid(id().getUuid());
    }

    @Subscribe
    void on(DishRemoved event) {
        var dishes = builder().getDishList();
        for (var i = 0; i < dishes.size(); i++) {
            var dish = dishes.get(i);
            if (event.getDish().equals(dish)) {
                builder().removeDish(i);
                return;
            }
        }
        builder().setUuid(id().getUuid());
    }

    @Override
    protected void onBeforeCommit() {
        builder().setUuid(id().getUuid());
    }
}
