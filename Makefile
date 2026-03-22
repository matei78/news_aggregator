SRC_DIR := .
BUILD_DIR := .
LIB_DIR := ..

CLASSPATH := $(BUILD_DIR):$(LIB_DIR)/*:$(BUILD_DIR)/*

SOURCES := $(wildcard $(SRC_DIR)/*.java)
CLASSES := $(patsubst $(SRC_DIR)/%.java,$(BUILD_DIR)/%.class,$(SOURCES))

.PHONY: build clean

build: $(BUILD_DIR) $(CLASSES)

$(BUILD_DIR):
	mkdir -p $(BUILD_DIR)

$(BUILD_DIR)/%.class: $(SRC_DIR)/%.java
	javac -cp "$(CLASSPATH)" -d $(BUILD_DIR) $<

run: build
	java -cp "$(CLASSPATH)" Tema1 $(ARGS)

clean:
	rm -f $(BUILD_DIR)/*.class
