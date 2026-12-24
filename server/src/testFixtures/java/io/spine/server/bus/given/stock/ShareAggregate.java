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

package io.spine.server.bus.given.stock;

import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.server.tuple.Pair;
import io.spine.test.bus.Buy;
import io.spine.test.bus.PriceDropped;
import io.spine.test.bus.PriceRaised;
import io.spine.test.bus.Sell;
import io.spine.test.bus.Share;
import io.spine.test.bus.ShareId;
import io.spine.test.bus.ShareTraded;

import java.math.BigDecimal;

import static java.lang.Math.max;
import static java.math.RoundingMode.CEILING;

public final class ShareAggregate extends Aggregate<ShareId, Share, Share.Builder> {

    @Assign
    Pair<ShareTraded, PriceRaised> handle(Buy command) {
        var amount = command.getAmount();
        var traded = ShareTraded.newBuilder()
                .setShare(id())
                .setAmount(amount)
                .build();
        var percent = max(amount / 100.0f, 50.0f);
        var raised = PriceRaised.newBuilder()
                .setShare(id())
                .setPercent(percent)
                .build();
        builder().setId(traded.getShare());
        var priceBuilder = builder().getPriceBuilder();
        var oldPrice = priceBuilder.getUsd();
        var newPrice = oldPrice + percentage(oldPrice, raised.getPercent());
        priceBuilder.setUsd(newPrice);
        return Pair.of(traded, raised);
    }

    @Assign
    Pair<ShareTraded, PriceDropped> handle(Sell command) {
        var amount = command.getAmount();
        var traded = ShareTraded.newBuilder()
                .setShare(id())
                .setAmount(amount)
                .build();
        var percent = max(amount / 100.0f, 50.0f);
        var raised = PriceDropped.newBuilder()
                .setShare(id())
                .setPercent(percent)
                .build();
        builder().setId(traded.getShare());
        var priceBuilder = builder().getPriceBuilder();
        var oldPrice = priceBuilder.getUsd();
        var newPrice = oldPrice - percentage(oldPrice, raised.getPercent());
        priceBuilder.setUsd(newPrice);
        return Pair.of(traded, raised);
    }

    private static float percentage(float value, float percent) {
        var raise = (value * percent / 100.0f);
        var decimalRaise = BigDecimal.valueOf(raise);
        return decimalRaise.setScale(2, CEILING)
                           .floatValue();
    }
}
