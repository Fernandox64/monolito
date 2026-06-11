package com.example.catalog.kafka;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.*;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaConfig {
  @Value("${spring.kafka.bootstrap-servers}") String bootstrap;
  @Value("${topics.orders}") String orders;
  @Value("${topics.orderStatus}") String orderStatus;

  @Bean
  public Map<String,Object> producerProps(){
    Map<String,Object> m = new HashMap<>();
    m.put(org.apache.kafka.clients.producer.ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap);
    m.put(org.apache.kafka.clients.producer.ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, org.apache.kafka.common.serialization.StringSerializer.class);
    m.put(org.apache.kafka.clients.producer.ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, org.springframework.kafka.support.serializer.JsonSerializer.class);
    return m;
  }
  @Bean public ProducerFactory<String,Object> pf(){ return new DefaultKafkaProducerFactory<>(producerProps()); }
  @Bean public KafkaTemplate<String,Object> kt(){ return new KafkaTemplate<>(pf()); }

  @Bean
  public Map<String,Object> consumerProps(){
    Map<String,Object> m = new HashMap<>();
    m.put(org.apache.kafka.clients.consumer.ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap);
    m.put(org.apache.kafka.clients.consumer.ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, org.apache.kafka.common.serialization.StringDeserializer.class);
    m.put(org.apache.kafka.clients.consumer.ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, org.springframework.kafka.support.serializer.JsonDeserializer.class);
    m.put(org.springframework.kafka.support.serializer.JsonDeserializer.TRUSTED_PACKAGES, "*");
    return m;
  }
  @Bean
  public ConcurrentKafkaListenerContainerFactory<String,Object> kafkaListenerContainerFactory(){
    ConcurrentKafkaListenerContainerFactory<String,Object> f = new ConcurrentKafkaListenerContainerFactory<>();
    f.setConsumerFactory(new DefaultKafkaConsumerFactory<>(consumerProps()));
    return f;
  }

  @Bean NewTopic tOrders(){ return new NewTopic(orders, 1, (short)1); }
  @Bean NewTopic tOrderStatus(){ return new NewTopic(orderStatus, 1, (short)1); }
}
