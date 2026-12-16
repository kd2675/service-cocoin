package com.example.cocoin.service.cocoin.api.biz;

import com.example.cocoin.database.crawling.repository.CoinREP;
import com.example.cocoin.database.pub.dto.OrderDTO;
import com.example.cocoin.database.pub.entity.MarketEntity;
import com.example.cocoin.database.pub.entity.OrderEntity;
import com.example.cocoin.database.pub.repository.MarketRepository;
import com.example.cocoin.database.pub.repository.OrderRepository;
import com.example.cocoin.database.pub.repository.UserRepository;
import com.example.cocoin.service.cocoin.api.dto.DelOrderDTO;
import com.example.cocoin.service.cocoin.api.dto.InsOrderDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.response.base.exception.GeneralException;
import org.example.core.response.base.vo.Code;
import org.example.database.database.auth.context.UserContext;
import org.example.database.database.auth.entity.UserEntity;
import org.example.log.annotation.LogOrder;
import org.example.log.annotation.Timer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {
    private final OrderRepository orderRepository;
    private final MarketRepository marketRepository;
    private final UserRepository userRepository;

    private final CoinREP coinREP;

    @Override
    @Transactional
    @LogOrder
    @Timer
    public OrderDTO order(InsOrderDTO insOrderDTO, UserContext userContext) {
        UserEntity userEntity = getUserEntity(userContext);

        if ("b".equals(insOrderDTO.getOrderSlct())) {
            this.orderBuy(insOrderDTO, userEntity);
        } else if ("s".equals(insOrderDTO.getOrderSlct())) {
            this.orderSell(insOrderDTO, userEntity);
        } else {
            throw new GeneralException(Code.VALIDATION_ERROR);
        }

        OrderEntity orderEntity = OrderEntity.builder()
                .orderSlct(insOrderDTO.getOrderSlct())
                .coinSlct(insOrderDTO.getCoinSlct())
                .marginSlct(insOrderDTO.getMarginSlct())
                .margin(insOrderDTO.getMargin())
                .price(insOrderDTO.getPrice())
                .cnt(insOrderDTO.getCnt())
                .userEntity(userEntity)
                .build();
        OrderEntity save = orderRepository.save(orderEntity);

        return OrderDTO.of(save);
    }

    private void orderBuy(InsOrderDTO insOrderDTO, UserEntity userEntity) {
        BigDecimal pointDec = new BigDecimal(userEntity.getWalletEntity().getPoint());
        double fullPrice = insOrderDTO.getPrice() * insOrderDTO.getCnt();
        BigDecimal fullPriceDec = new BigDecimal(fullPrice);
        if (pointDec.compareTo(fullPriceDec) < 0) {
            throw new GeneralException(Code.NOT_ENOUGH_POINT);
        }

        List<OrderEntity> byUserEntityAndOrderSlctAndCoinSlctAndMarginSlct = orderRepository.findByUserEntity_IdAndOrderSlctAndCoinSlctAndMarginSlct(
                userEntity.getId(),
                insOrderDTO.getOrderSlct(),
                insOrderDTO.getCoinSlct(),
                insOrderDTO.getMarginSlct()
        );

        byUserEntityAndOrderSlctAndCoinSlctAndMarginSlct.stream()
                .findAny()
                .ifPresent(
                        v -> {
                            if ((int) v.getMargin() != insOrderDTO.getMargin()) {
                                throw new GeneralException(Code.BAD_REQUEST);
                            }
                        }
                );

        byUserEntityAndOrderSlctAndCoinSlctAndMarginSlct.stream()
                .map(v -> BigDecimal.valueOf(v.getCnt()).multiply(BigDecimal.valueOf(v.getPrice())))
                .reduce(BigDecimal::add)
                .ifPresent(
                        v -> {
                            if (pointDec.subtract(v).compareTo(fullPriceDec) < 0) {
                                throw new GeneralException(Code.NOT_ENOUGH_POINT);
                            }
                        }
                );

        marketRepository.findByUserEntityInAndCoinSlctInAndMarginSlctIn(
                Collections.singletonList(userEntity),
                Collections.singletonList(insOrderDTO.getCoinSlct()),
                Collections.singletonList(insOrderDTO.getMarginSlct())
        ).ifPresent(
                v -> {
                    if ((int) v.getMargin() != insOrderDTO.getMargin()) {
                        throw new GeneralException(Code.BAD_REQUEST);
                    }
                }
        );
    }

    private void orderSell(InsOrderDTO insOrderDTO, UserEntity userEntity) {
        Double orderCnt = orderRepository.findByUserEntity_IdAndOrderSlctAndCoinSlctAndMarginSlct(
                        userEntity.getId(),
                        insOrderDTO.getOrderSlct(),
                        insOrderDTO.getCoinSlct(),
                        insOrderDTO.getMarginSlct()
                ).stream()
                .map(OrderEntity::getCnt)
                .reduce(Double::sum)
                .orElse(0D);

        MarketEntity marketEntity = marketRepository.findByUserEntityInAndCoinSlctInAndMarginSlctIn(
                Collections.singletonList(userEntity),
                Collections.singletonList(insOrderDTO.getCoinSlct()),
                Collections.singletonList(insOrderDTO.getMarginSlct())
        ).orElseThrow(() -> new GeneralException(Code.BAD_REQUEST));

        if (Double.compare(orderCnt + insOrderDTO.getCnt(), marketEntity.getCnt()) > 0) {
            throw new GeneralException(Code.BAD_REQUEST);
        }
    }

    @Override
    @Transactional
    @LogOrder
    public void cancel(DelOrderDTO delOrderDTO, UserContext userContext) {
        UserEntity userEntity = getUserEntity(userContext);

        OrderEntity orderEntity = orderRepository.findByIdIn(
                Collections.singletonList(
                        delOrderDTO.getId()
                )
        ).orElseThrow(
                () -> new GeneralException(Code.NO_SEARCH_ORDER)
        );

        if (!Objects.equals(userEntity.getId(), orderEntity.getUserEntity().getId())) {
            throw new GeneralException(Code.BAD_REQUEST);
        }

        orderRepository.delete(orderEntity);

        double fullPrice = orderEntity.getPrice() * orderEntity.getCnt();
    }

    private UserEntity getUserEntity(UserContext userContext) {
        if (userContext == null || userContext.getUserId() == null) {
            throw new GeneralException(Code.NO_SEARCH_USER);
        }

        return userRepository.findById(userContext.getUserId())
                .orElseThrow(() -> new GeneralException(Code.NO_SEARCH_USER));
    }

//    @Override
//    @Transactional
//    public void marketOrder(InsMarketDTO insMarketDTO, UserEntity userEntity) {
//        CoinEntity coinEntity = coinREP.findTopByOrderByIdDesc();
//        double coinPrice = Double.parseDouble(coinEntity.getClosingPrice());
//
//        double fullPrice = coinPrice * insMarketDTO.getCnt();
//
//        if ("b".equals(insMarketDTO.getOrderSlct()) && userEntity.getWalletEntity().getPoint() < fullPrice) {
//            throw new GeneralException(Code.NOT_ENOUGH_POINT);
//        }
//
//        marketRepository.findByUserEntityInAndCoinSlctInAndMarginSlctIn(
//                Collections.singletonList(userEntity),
//                Collections.singletonList(insMarketDTO.getCoinSlct()),
//                Collections.singletonList(insMarketDTO.getMarginSlct())
//        ).ifPresentOrElse(
//                marketEntity -> {
//                    if ("b".equals(insMarketDTO.getOrderSlct())) {
//                        marketAdjust(insMarketDTO, userEntity, marketEntity, coinPrice);
//                    } else if ("s".equals(insMarketDTO.getOrderSlct())) {
//                        marketSell(insMarketDTO, userEntity, marketEntity, coinPrice);
//                    }
//                },
//                () -> {
//                    if ("b".equals(insMarketDTO.getOrderSlct())) {
//                        marketBuy(insMarketDTO, userEntity, coinPrice);
//                    } else if ("s".equals(insMarketDTO.getOrderSlct())) {
//                        throw new GeneralException(Code.BAD_REQUEST);
//                    }
//                }
//        );
//    }
//
//    private void marketAdjust(InsMarketDTO insMarketDTO, UserEntity userEntity, MarketEntity marketEntity, Double coinPrice) {
//        if ((int) insMarketDTO.getMargin() != marketEntity.getMargin()) {
//            throw new GeneralException(Code.BAD_REQUEST);
//        }
//
//        Integer margin = marketEntity.getMargin();
//        Double price = marketEntity.getPrice();
//        Double cnt = marketEntity.getCnt();
//        Double cleanPrice = marketEntity.getCleanPrice();
//
//        double oldFullPrice = price * cnt;
//        double orderFullPrice = coinPrice * insMarketDTO.getCnt();
//
//        double newFullPrice = oldFullPrice + orderFullPrice;
//        double newCnt = cnt + insMarketDTO.getCnt();
//        double newPrice = newFullPrice / newCnt;
//
//        double newCleanPrice;
//        String marginSlct = marketEntity.getMarginSlct();
//        if ("l".equals(marginSlct)) {
//            newCleanPrice = newPrice - newPrice * (((double) 100 / margin) / 100);
//        } else if ("s".equals(marginSlct)) {
//            newCleanPrice = newPrice + newPrice * (((double) 100 / margin) / 100);
//        } else {
//            throw new GeneralException(Code.BAD_REQUEST);
//        }
//
//        marketEntity.marketAdjust(newPrice, newCnt, newCleanPrice);
//
//        marketRepository.save(marketEntity);
//
//        WalletEntity walletEntity = userEntity.getWalletEntity();
//        walletEntity.buy(orderFullPrice);
//        userEntity.setWalletEntity(walletEntity);
//        userRepository.save(userEntity);
//    }
//
//    private void marketSell(InsMarketDTO insMarketDTO, UserEntity userEntity, MarketEntity marketEntity, Double coinPrice) {
//        if ((int) insMarketDTO.getMargin() != marketEntity.getMargin()) {
//            throw new GeneralException(Code.BAD_REQUEST);
//        }
//
//        Integer margin = marketEntity.getMargin();
//        Double price = marketEntity.getPrice();
//        Double cnt = marketEntity.getCnt();
//        String marginSlct = marketEntity.getMarginSlct();
//
//        double orderFullPrice = coinPrice * insMarketDTO.getCnt();
//
//        if (Double.compare(insMarketDTO.getCnt(), marketEntity.getCnt()) > 0) {
//            throw new GeneralException(Code.BAD_REQUEST);
//        } else if (Double.compare(insMarketDTO.getCnt(), marketEntity.getCnt()) == 0) {
//            marketRepository.delete(marketEntity);
//        } else {
//            marketEntity.sell(cnt - insMarketDTO.getCnt());
//            marketRepository.save(marketEntity);
//        }
//
//        Double resultPrice;
//        if ("l".equals(marginSlct)) {
//            resultPrice = (marketEntity.getPrice() * marketEntity.getCnt()) + ((coinPrice - marketEntity.getPrice()) * marketEntity.getMargin() * insMarketDTO.getCnt());
//        } else if ("s".equals(marginSlct)) {
//            resultPrice = (marketEntity.getPrice() * marketEntity.getCnt()) + ((marketEntity.getPrice() - coinPrice) * marketEntity.getMargin() * insMarketDTO.getCnt());
//        } else {
//            throw new GeneralException(Code.BAD_REQUEST);
//        }
//
//        WalletEntity walletEntity = userEntity.getWalletEntity();
//        walletEntity.sell(resultPrice);
//        userEntity.setWalletEntity(walletEntity);
//        userRepository.save(userEntity);
//    }
//
//    private void marketBuy(InsMarketDTO insMarketDTO, UserEntity userEntity, Double coinPrice) {
//        double newCleanPrice;
//        String marginSlct = insMarketDTO.getMarginSlct();
//        if ("l".equals(marginSlct)) {
//            newCleanPrice = coinPrice - coinPrice * (((double) 100 / insMarketDTO.getMargin()) / 100);
//        } else if ("s".equals(marginSlct)) {
//            newCleanPrice = coinPrice + coinPrice * (((double) 100 / insMarketDTO.getMargin()) / 100);
//        } else {
//            throw new GeneralException(Code.BAD_REQUEST);
//        }
//
//        MarketEntity marketEntity = MarketEntity.builder()
//                .coinSlct(insMarketDTO.getCoinSlct())
//                .marginSlct(insMarketDTO.getMarginSlct())
//                .margin(insMarketDTO.getMargin())
//                .price(coinPrice)
//                .cnt(insMarketDTO.getCnt())
//                .cleanPrice(newCleanPrice)
//                .userEntity(userEntity)
//                .build();
//
//        marketRepository.save(marketEntity);
//
//        WalletEntity walletEntity = userEntity.getWalletEntity();
//        walletEntity.buy(coinPrice * insMarketDTO.getCnt());
//        userEntity.setWalletEntity(walletEntity);
//        userRepository.save(userEntity);
//    }
}
