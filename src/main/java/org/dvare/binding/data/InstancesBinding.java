package org.dvare.binding.data;

import org.dvare.debug.DebugEvent;
import org.dvare.debug.DebugOptions;
import org.dvare.debug.DebugTrace;

import java.util.List;
import java.util.function.Consumer;
import java.util.HashMap;
import java.util.Map;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
public class InstancesBinding {
    private Map<String, Object> instances = new HashMap<>();

    private DebugTrace trace;

    /** Start fresh on each evaluation, even when the caller reuses the same inputs. */
    public void beginEvaluation(DebugOptions options, Consumer<DebugEvent> listener) {
        if (trace != null) {
            trace.resetLog();
        }
        trace = new DebugTrace(instances, options, listener);
    }

    /** Direct expression interpretation retains the historical print context. */
    public DebugTrace debugTrace() {
        if (trace == null) {
            beginEvaluation(DebugOptions.LEGACY, null);
        }
        return trace;
    }

    /** Read ordered observations from the most recent evaluation. */
    public List<DebugEvent> getDebugEvents() {
        return trace == null ? List.of() : trace.events();
    }

    /** Keep function arguments private while sharing diagnostics with the caller. */
    public InstancesBinding functionScope() {
        InstancesBinding local = new InstancesBinding();
        local.trace = debugTrace();
        return local;
    }

    /** Copy context bindings for an iteration or local program, retaining its trace. */
    public InstancesBinding childScope() {
        InstancesBinding local = functionScope();
        local.instances.putAll(instances);
        return local;
    }

    public InstancesBinding() {

    }

    public InstancesBinding(Map<String, Object> instances) {
        if (instances != null) {
            this.instances = instances;
        }
    }

    public void addInstance(String name, Object instance) {
        if (name != null) {
            instances.put(name, instance);
        }

    }


    public void addInstanceItem(String instanceName, String itemName, Object value) {
        if (instanceName != null) {
            Object instance = instances.get(instanceName);
            if (instance == null) {
                instance = new DataRow();
            }
            if (instance instanceof DataRow) {
                DataRow dataRow = (DataRow) instance;
                dataRow.addData(itemName, value);
                instances.put(instanceName, instance);

            }
        }

    }

    public Object getInstance(String name) {
        if (instances.containsKey(name)) {
            return instances.get(name);
        }
        return null;
    }

    public void removeInstance(String name) {
        instances.remove(name);
    }

    public void removeInstanceItem(String instanceName, String itemName) {
        if (instanceName != null) {
            Object instance = instances.get(instanceName);
            if (instance != null) {
                DataRow dataRow = (DataRow) instance;
                dataRow.getData().remove(itemName);
                instances.put(instanceName, instance);
            }
        }
    }

    public Map<String, Object> getInstances() {
        return instances;
    }

    public void setInstances(Map<String, Object> instances) {
        trace = null;
        this.instances = instances;
    }


}
